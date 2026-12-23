package com.example.starborn.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.ui.DesktopStarbornTheme
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.ui.AnsweringLampReveal
import com.example.starborn.desktop.ui.DesktopBitmapPainter
import com.example.starborn.desktop.ui.rememberDesktopAssetPainter
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DesktopMilestoneHAudioTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun milestoneHAssetsResolveAndKeepJedOnNovasSharedTheme() {
        val dir = Files.createTempDirectory("starborn-milestone-h-assets-").toFile()
        val services = DesktopAppServices(dir)
        try {
            val driver = services.audioDriver as DesktopAudioDriver
            val requiredCues = listOf(
                "music_nova_bench_intimate",
                "music_nova_farewell",
                "amb_w1_workshop_disconnected",
                "amb_w1_mine_seam_hum",
                "amb_w1_fork_87khz_lock",
                "sfx_w1_projector_tin_tap",
                "sfx_w1_cutter_seam_resonance",
                "sfx_w1_roll_tag_restore",
                "sfx_w1_printer_ribbon_stop",
                "sfx_w1_wave_cancel_null",
                "sfx_w1_chime_harmonic_lock",
                "sfx_w1_wrench_brake_strain",
                "sfx_w1_lift_clamp_release",
                "sfx_w1_lift_shutters_seal",
                "sfx_w1_distant_lamp_click"
            )
            for (cue in requiredCues) {
                assertTrue("Expected packaged audio asset for '$cue'", driver.hasCue(cue))
            }

            // Creative rule: G-major separate Jed tracks remain unbound across World 1
            val bindingsText = File("../app/src/main/assets/audio_bindings.json").takeIf { it.exists() }?.readText()
                ?: File("app/src/main/assets/audio_bindings.json").readText()
            val dialogueText = File("../app/src/main/assets/dialogue.json").takeIf { it.exists() }?.readText()
                ?: File("app/src/main/assets/dialogue.json").readText()

            assertFalse(bindingsText.contains("music_jed_theme"))
            assertFalse(bindingsText.contains("music_w1_jed_workshop"))
            assertFalse(dialogueText.contains("music_jed_theme"))
            assertFalse(dialogueText.contains("music_w1_jed_workshop"))
            assertFalse("Disposal order must not trigger World 3 music_w3_archive_stealth", dialogueText.contains("music_w3_archive_stealth"))
            val fork = requireNotNull(services.cinematicService.scene("scene_relic_sync"))
            assertEquals("amb_w1_fork_87khz_lock", fork.ambientCue)
            assertTrue(fork.steps.none { it.musicCue == "music_orion_theme" })
            val lift = requireNotNull(services.cinematicService.scene("scene_w1_lift_separation"))
            val radio = lift.steps.single { it.interaction?.startAudioCue == "sfx_w1_radio_carrier" }
            assertTrue(radio.interaction?.duckMusicOnHold == true)
            assertEquals(0.14f, radio.musicGain)
            assertTrue(dialogueText.contains("\"music\": \"music_nova_bench_intimate\""))
        } finally {
            services.close()
            dir.deleteRecursively()
        }
    }

    @Test
    fun disconnectedWorkshopAnsweringLampsAndPostWardenBayHonorSilenceAndResonance() =
        verifyLampSequence(reducedMotion = false)

    @Test
    fun reducedMotionUsesOneReplyAndRestoresBayAmbience() =
        verifyLampSequence(reducedMotion = true)

    private fun verifyLampSequence(reducedMotion: Boolean) {
        val dir = Files.createTempDirectory("starborn-milestone-h-runtime-").toFile()
        val audio = RecordingAudioDriver()
        val services = DesktopAppServices(dir, audio)
        try {
            assertTrue(services.startNewGame())

            // 1. Disconnected Workshop after cutter surge switches to amb_w1_workshop_disconnected with un-scored room hush
            assertTrue(
                services.saveManager.saveGame(
                    1,
                    services.sessionStore.state.value.copy(
                        hubId = "hub_1_homestead",
                        roomId = "workshop_floor",
                        completedMilestones = setOf("ms_w1_mq01_bunk_light_on", "ms_w1_mq01_cutter_surge")
                    ),
                    "Jed's Workshop"
                )
            )
            assertTrue(services.loadSlot(1))
            audio.commands.clear()
            val workshopRuntime = services.exploration
            compose.runOnIdle { workshopRuntime.setExplorationVisible(true) }
            compose.waitUntil(5_000) {
                workshopRuntime.uiState.value.currentRoom?.id == "workshop_floor" &&
                    !workshopRuntime.uiState.value.isLoading &&
                    audio.commands.isNotEmpty()
            }
            assertTrue(
                "Disconnected workshop should play floor-slab D2/A2 hum: ${audio.commands}",
                audio.commands.filterIsInstance<AudioCommand.Play>().any {
                    it.type == AudioCueType.AMBIENT && it.cueId == "amb_w1_workshop_disconnected"
                }
            )
            assertFalse(
                "Disconnected workshop immediately post-surge should suppress upbeat Homestead music",
                audio.commands.filterIsInstance<AudioCommand.Play>().any {
                    it.type == AudioCueType.MUSIC && it.cueId == "music_w1_homestead_explore"
                }
            )

            // 2. Answering Lamps reveal silences music & alarms, clicks at 0.65s and 1.20s, and leaves 140 BPM escape music off post-Warden
            assertTrue(
                services.saveManager.saveGame(
                    2,
                    services.sessionStore.state.value.copy(
                        hubId = "hub_2_logistics",
                        roomId = "launch_bay",
                        completedMilestones = setOf("ms_w1_mq03_complete", "ms_w1_mq04_complete", "ms_w1_warden_defeated")
                    ),
                    "Pod Bay"
                )
            )
            assertTrue(services.loadSlot(2))
            audio.commands.clear()
            val bayRuntime = services.exploration
            compose.runOnIdle { bayRuntime.setExplorationVisible(true) }
            compose.waitUntil(5_000) {
                bayRuntime.uiState.value.currentRoom?.id == "launch_bay" && !bayRuntime.uiState.value.isLoading
            }

            compose.mainClock.autoAdvance = false
            compose.setContent {
                DesktopStarbornTheme(services) {
                    Box(Modifier.size(1280.dp, 720.dp)) {
                        AnsweringLampReveal(
                            milestones = setOf("ms_w1_mq04_complete", "ms_w1_warden_defeated"),
                            seen = false,
                            reducedMotion = reducedMotion,
                            markSeen = bayRuntime::markAnsweringLampsSeen,
                            onStageAudio = bayRuntime::onAnsweringLampStageAudio
                        ) { path -> rememberDesktopAssetPainter(path, services.assetProvider) as? DesktopBitmapPainter }
                    }
                }
            }
            compose.waitUntil(10_000) {
                compose.mainClock.advanceTimeBy(16)
                compose.waitForIdle()
                bayRuntime.uiState.value.roomState["lamps_answered"] == true
            }
            fun replies() = audio.commands.filterIsInstance<AudioCommand.Play>()
                .filter { it.cueId == "sfx_w1_distant_lamp_click" }
            assertTrue(audio.commands.filterIsInstance<AudioCommand.Play>().none { it.type == AudioCueType.AMBIENT })
            if (!reducedMotion) {
                compose.mainClock.advanceTimeBy(550)
                assertTrue("Keep the initial pause before the first reply", replies().isEmpty())
                compose.mainClock.advanceTimeBy(200)
            }
            compose.waitUntil(2_000) { replies().size == 1 }
            assertEquals(-0.36f, replies().single().pan)
            compose.mainClock.advanceTimeBy(600)
            if (!reducedMotion) {
                compose.waitUntil(2_000) { replies().size == 2 }
                assertEquals(0.34f, replies().last().pan)
            }
            compose.mainClock.advanceTimeBy(if (reducedMotion) 2100 else 1600)
            compose.waitUntil(2_000) {
                audio.commands.filterIsInstance<AudioCommand.Play>().any { it.cueId == "amb_bunkroom_hum" }
            }
            compose.waitForIdle()
            assertEquals(if (reducedMotion) 1 else 2, replies().size)
            assertFalse(
                "Post-Warden Pod Bay must not restart 140 BPM music_w1_launch_escape or amb_launch_alarm: ${audio.commands}",
                audio.commands.filterIsInstance<AudioCommand.Play>().any {
                    it.cueId == "music_w1_launch_escape" || it.cueId == "amb_launch_alarm"
                }
            )
        } finally {
            services.close()
            dir.deleteRecursively()
        }
    }
}
