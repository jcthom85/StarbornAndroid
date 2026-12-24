package com.example.starborn.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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

    @Test fun illustratedDialoguePreservesBreakfastRepliesAndOrderTiming() {
        val directory = Files.createTempDirectory("starborn-w1-dialogue-").toFile()
        val services = DesktopAppServices(directory, RecordingAudio())
        try {
            val lines = services.dialogueDataSource.loadDialogue().associateBy { it.id }
            val id = mutableStateOf("jed_w1_mq01_intro_5")
            val snapshots = File("build/reports/desktop/screenshots").apply { mkdirs() }
            var answer: String? = null
            compose.setContent {
                DesktopStarbornTheme {
                    val line = lines.getValue(id.value)
                    val session = requireNotNull(services.dialogueService.startDialogueAt(line.id))
                    val choices = session.choices().map { DialogueChoiceUi(it.id, it.text, isExit = session.isExitOption(it)) }
                    Box(Modifier.requiredSize(960.dp, 540.dp).testTag("stage")) {
                        com.example.starborn.ui.cinematic.StoryDialogue(
                            DialogueUi(line, "images/characters/emotes/jed_happy.png", null), Modifier,
                            loadArt = { path -> rememberDesktopAssetPainter(path, services.assetProvider) as? DesktopBitmapPainter }
                        ) { staged, modifier ->
                            DesktopAuthoredDialogueOverlay(services, staged, choices,
                                onAdvance = {}, onChoice = { answer = it }, onPlayVoice = {},
                                revealAllRequest = 1, modifier = modifier.padding(32.dp))
                        }
                    }
                }
            }
            fun shot(name: String) {
                compose.waitUntil(10_000) { compose.onAllNodesWithTag("w1_${name}_v1").fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithTag("w1_${name}_v1").assertIsDisplayed()
                ImageIO.write(compose.onNodeWithTag("stage").captureToImage().asAwtImage(), "png",
                    File(snapshots, "w1-$name.png"))
            }
            shot("breakfast")
            for (choice in lines.getValue(id.value).options.orEmpty()) {
                compose.onNodeWithText(choice.text, substring = true).assertIsDisplayed().performClick()
                assertEquals(choice.id, answer)
            }
            compose.runOnIdle { id.value = "zeke_w1_disposal_form" }
            compose.onNodeWithTag("w1_breakfast_v1").assertDoesNotExist()
            compose.onNodeWithTag("w1_order_v1").assertDoesNotExist()
            compose.runOnIdle { id.value = "zeke_w1_reader_warning" }
            shot("order")
            compose.runOnIdle { id.value = "zeke_w1_mq02_override_choice" }
            compose.onNodeWithTag("w1_order_v1").assertDoesNotExist()
        } finally { services.close(); directory.deleteRecursively() }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun approvedStoryStillsRenderInWidescreen() {
        val directory = Files.createTempDirectory("starborn-approved-cinematics-").toFile()
        val services = DesktopAppServices(directory, RecordingAudio())
        try {
            val frames = listOf(
                Triple("scene_relic_sync", 1, "w1_relic_sync_lock_caption.webp"),
                Triple("scene_w4_rylos_spared", 1, "w4_rylos_hatch_caption.webp"),
                Triple("scene_w5_anchor_stasis", 2, "w5_stasis_elara_v3.webp"),
                Triple("scene_w6_final_note", 9, "w6_ending_catch_v1_arm_fix.webp"),
                Triple("scene_w6_final_note", 10, "w6_ending_crossing_wide_v2_revised.webp"),
                Triple("scene_cutter_sweep", 0, "w1_cutter_clean_pass_v1_workshop.webp"),
                Triple("scene_cutter_sweep", 1, "w1_cutter_overload_v1_workshop.webp"),
                Triple("scene_cutter_surge", 1, "w1_cutter_surge_steady_v2_workshop.webp")
            ).map { (id, index, filename) ->
                val scene = requireNotNull(services.cinematicService.scene(id))
                assertEquals("images/cinematics/$filename", scene.steps[index].imagePath)
                assertTrue(services.assetProvider.exists("images/desktop/cinematics/$filename"))
                buildDesktopScreeningUiState(scene, index)
            }
            val activeFrame = mutableStateOf(frames.first())
            val snapshots = File("build/reports/desktop/screenshots").apply { mkdirs() }
            compose.setContent {
                DesktopStarbornTheme {
                    Box(Modifier.requiredSize(896.dp, 504.dp).testTag("widescreen still")) {
                        DesktopCinematicOverlay(activeFrame.value, services, onAdvance = {}, onSkip = {})
                    }
                }
            }
            val still = compose.onNodeWithTag("widescreen still")
            for (frame in frames) {
                compose.runOnIdle { activeFrame.value = frame }
                lateinit var rendered: java.awt.image.BufferedImage
                compose.waitUntil(15_000) {
                    rendered = still.captureToImage().asAwtImage()
                    // Wait for the asynchronous backdrop decode before saving the frame.
                    val edgeRegion = rendered.getSubimage(rendered.width / 12, rendered.height / 8, 24, 24)
                    val colors = edgeRegion.getRGB(0, 0, 24, 24, null, 0, 24).toSet()
                    colors.size > 30
                }
                ImageIO.write(rendered, "png", File(snapshots, "${frame.sceneId}-${frame.stepIndex}-widescreen.png"))
            }
        } finally {
            services.close()
            directory.deleteRecursively()
        }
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
            assertEquals("music_intro_nova_wordmark", services.exploration.uiState.value.cinematic?.step?.musicCue)
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(screenshots, "intro-starborn-title-card.png"))
            compose.mainClock.advanceTimeBy(13_400)
            assertEquals(10, services.exploration.uiState.value.cinematic?.stepIndex)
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

    @Test fun theEighthStarReturnsBeforeTheShieldImpact() {
        val directory = Files.createTempDirectory("starborn-eighth-star-").toFile()
        val services = DesktopAppServices(directory, RecordingAudio())
        try {
            val launch = requireNotNull(services.cinematicService.scene("scene_launch_crash"))
            val sky = buildDesktopScreeningUiState(launch, 1)
            assertTrue("shield_stars" in sky.step.vfx)
            assertTrue(sky.step.text.isEmpty())
            assertEquals(CinematicAdvanceMode.AUTO, sky.step.advanceMode)
            assertEquals(0f, launch.steps[1].musicGain)
            assertEquals(1f, launch.steps[2].musicGain)
            assertTrue(launch.steps[2].text.contains("pulling left"))
            val comparison = sky.copy(step = sky.step.copy(type = CinematicStepType.DIALOGUE,
                captionStyle = CinematicCaptionStyle.DIALOGUE, speaker = "Nova", text = "There are so many.",
                advanceMode = CinematicAdvanceMode.TAP))
            val scene = mutableStateOf(sky)
            val folder = File("build/reports/desktop/screenshots").apply { mkdirs() }
            compose.mainClock.autoAdvance = false
            compose.setContent {
                DesktopStarbornTheme {
                    Box(Modifier.requiredSize(896.dp, 504.dp).testTag("nova-sky")) {
                        DesktopCinematicOverlay(scene.value, services, onAdvance = {}, onSkip = {})
                    }
                }
            }
            val view = compose.onNodeWithTag("nova-sky")
            for ((name, frame) in listOf("silent" to sky, "spoken" to comparison)) {
                compose.runOnIdle { scene.value = frame }
                compose.mainClock.advanceTimeBy(1800)
                compose.waitUntil(10_000) {
                    compose.mainClock.advanceTimeByFrame()
                    val image = view.captureToImage().asAwtImage()
                    val colors = image.getRGB(380, 80, 128, 128, null, 0, 128).toSet()
                    colors.size > 100
                }
                ImageIO.write(view.captureToImage().asAwtImage(), "png", File(folder, "nova-sky-$name.png"))
            }
        } finally { services.close(); directory.deleteRecursively() }
    }

    @Test fun cargoLiftKeepsNovasFarewellThemeThroughTheRadioCall() {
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
            repeat(5) { compose.runOnIdle { runtime.advanceDialogue() } }
            compose.waitUntil(10_000) { heard("music_nova_farewell") }
            var dialogueGuard = 0
            while (runtime.uiState.value.activeDialogue?.line?.id != "jed_w1_mq04_sacrifice_7" && dialogueGuard++ < 15) {
                compose.runOnIdle {
                    val choices = runtime.uiState.value.dialogueChoices
                    if (choices.isNotEmpty()) {
                        runtime.onDialogueChoiceSelected(choices.first().id)
                    } else {
                        runtime.advanceDialogue()
                    }
                }
            }
            assertEquals("jed_w1_mq04_sacrifice_7", runtime.uiState.value.activeDialogue?.line?.id)
            compose.mainClock.autoAdvance = false
            compose.runOnIdle { runtime.advanceDialogue() }
            fun awaitStep(index: Int) {
                compose.waitUntil(60_000) {
                    compose.mainClock.advanceTimeBy(250)
                    runtime.uiState.value.cinematic?.let {
                        it.sceneId == "scene_w1_lift_separation" && it.stepIndex == index
                    } == true
                }
            }
            awaitStep(0)
            assertFalse(heard("sfx_cine_zeke_radio_squelch"))
            awaitStep(1)
            assertEquals("HOLD TO TRANSMIT", runtime.uiState.value.cinematic?.step?.interaction?.prompt)
            val step = requireNotNull(runtime.uiState.value.cinematic).step
            assertEquals(0.14f, step.musicGain)
            assertFalse(step.useHoldRamp)
            assertTrue(step.copy(musicGain = null).useHoldRamp)
            assertFalse(heard("sfx_cine_zeke_radio_squelch"))
            compose.runOnIdle { runtime.advanceCinematic() }
            awaitStep(2)
            compose.waitUntil(5_000) {
                compose.mainClock.advanceTimeByFrame()
                heard("sfx_cine_zeke_radio_squelch")
            }
            assertEquals("Zeke", runtime.uiState.value.cinematic?.step?.speaker)
            compose.runOnIdle { runtime.advanceCinematic() }
            awaitStep(3)
            assertEquals("Zeke", runtime.uiState.value.cinematic?.step?.speaker)
            val music = audio.commands.dropWhile { it !is AudioCommand.Play || it.cueId != "music_nova_farewell" }
                .filter { it.type == AudioCueType.MUSIC }
            assertTrue(music.filterIsInstance<AudioCommand.Play>().single().loop)
            assertFalse("Unexpected score stop during the farewell: $music", music.any { it is AudioCommand.Stop })
            assertTrue(music.filterIsInstance<AudioCommand.Duck>().any { it.gain == 0.14f })
            assertTrue(music.filterIsInstance<AudioCommand.Duck>().any { it.gain == 0.52f })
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

    @Test fun introTitleCardAllowsSingleTapAdvanceAfterTwoPointFiveSeconds() {
        val directory = Files.createTempDirectory("starborn-title-tap-").toFile()
        val audio = RecordingAudio()
        val services = DesktopAppServices(directory, audio)
        var advances = 0
        try {
            val state = CinematicUiState(
                sceneId = "intro_prologue",
                title = "The Signal - Twenty Years Earlier",
                backdrop = CinematicBackdrop.BLACK,
                presentation = CinematicPresentation.ILLUSTRATED,
                stepIndex = 10,
                stepCount = 11,
                step = CinematicStepUi(
                    type = CinematicStepType.NARRATION,
                    speaker = null,
                    text = "Hold the Stars",
                    imagePath = "images/cinematics/intro_title_wordmark.webp",
                    durationSeconds = 29.2,
                    fadeOutSeconds = 8.2,
                    advanceMode = CinematicAdvanceMode.AUTO,
                    captionStyle = CinematicCaptionStyle.NONE,
                    musicCue = "music_intro_nova_wordmark"
                )
            )
            compose.mainClock.autoAdvance = false
            compose.setContent { DesktopStarbornTheme { DesktopCinematicOverlay(state, services, { advances++ }, {}) } }
            compose.mainClock.advanceTimeBy(1_500)
            compose.onRoot().performMouseInput { click() }
            compose.mainClock.advanceTimeBy(700)
            assertEquals("Early taps within the first 2.5s must not clip the title reveal", 0, advances)

            compose.mainClock.advanceTimeBy(450)
            compose.mainClock.advanceTimeByFrame()
            compose.onRoot().performMouseInput { click() }
            compose.waitUntil(3_000) {
                compose.mainClock.advanceTimeBy(100)
                advances == 1
            }
            assertEquals(1, advances)
        } finally {
            services.close()
            directory.deleteRecursively()
        }
    }
}
