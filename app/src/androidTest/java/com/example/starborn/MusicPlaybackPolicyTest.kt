package com.example.starborn

import android.content.Context
import android.os.SystemClock
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.domain.audio.*
import org.junit.Assert.*
import org.junit.Test

/** Uses real bundled tracks and ExoPlayer to check positions, not only command flags. */
class MusicPlaybackPolicyTest {
    @Test fun milestoneHCuesResolveFromInstalledAssetsAndResources() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cues = listOf(
            "music_nova_bench_intimate",
            "music_nova_farewell",
            "sfx_w1_projector_tin_tap",
            "sfx_w1_cutter_seam_resonance",
            "amb_w1_workshop_disconnected",
            "amb_w1_mine_seam_hum",
            "sfx_w1_roll_tag_restore",
            "sfx_w1_printer_ribbon_stop",
            "sfx_w1_wave_cancel_null",
            "amb_w1_fork_87khz_lock",
            "sfx_w1_chime_harmonic_lock",
            "sfx_w1_wrench_brake_strain",
            "sfx_w1_lift_clamp_release",
            "sfx_w1_lift_shutters_seal",
            "sfx_w1_distant_lamp_click",
        )
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val driver = AudioCuePlayer(context)
            try {
                for (cue in cues) {
                    assertTrue(cue, driver.hasCue(cue))
                    val stream = if (cue.startsWith("sfx_")) {
                        val id = context.resources.getIdentifier(cue, "raw", context.packageName)
                        context.resources.openRawResource(id)
                    } else {
                        context.assets.open("audio/$cue.mp3")
                    }
                    stream.use { assertTrue(cue, it.read() >= 0) }
                }
            } finally {
                driver.release()
            }
        }
    }

    @Test fun temporaryShopMusicRestoresExplorationPositionWithFade() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        lateinit var driver: AudioCuePlayer
        val musicField = AudioCuePlayer::class.java.getDeclaredField("musicPlayer").apply { isAccessible = true }
        fun player(): ExoPlayer = musicField.get(driver) as ExoPlayer
        val router = AudioRouter(AudioBindings(music = mapOf("hub" to "music_w1_homestead_explore")))
        fun main(action: () -> Unit) = instrumentation.runOnMainSync(action)
        fun await(message: String, condition: () -> Boolean) {
            val deadline = SystemClock.uptimeMillis() + 10000
            while (SystemClock.uptimeMillis() < deadline) {
                var done = false
                main { done = condition() }
                if (done) return
                SystemClock.sleep(25)
            }
            fail(message)
        }
        main {
            driver = AudioCuePlayer(context)
            driver.execute(router.commandsForRoom("hub", "room"))
        }
        try {
            await("Exploration ready") { player().isPlaying }
            main { player().seekTo(12000) }
            await("Exploration seek") { player().currentPosition >= 12000 }
            lateinit var shop: AudioRouter.TemporaryMusic
            main { shop = router.temporaryMusic("music_shop_cozy"); driver.execute(shop.enter) }
            await("Shop ready") { player().isPlaying }
            main {
                driver.execute(shop.restore())
                assertTrue("Fade starts quietly", player().volume < .1f)
            }
            await("Exploration resumes saved position and fades in") {
                player().isPlaying && player().currentPosition in 12000..20000 && player().volume > .1f
            }
        } finally { main { driver.release() } }
    }

    @Test fun combatStartsFreshWhileExplorationResumesAndNewSessionsClearHistory() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        lateinit var driver: AudioCuePlayer
        val musicField = AudioCuePlayer::class.java.getDeclaredField("musicPlayer").apply { isAccessible = true }
        fun player(): ExoPlayer = musicField.get(driver) as ExoPlayer
        fun main(action: () -> Unit) = instrumentation.runOnMainSync(action)
        fun await(message: String, condition: () -> Boolean) {
            val deadline = SystemClock.uptimeMillis() + 10000
            while (SystemClock.uptimeMillis() < deadline) {
                var success = false
                main { success = condition() }
                if (success) return
                SystemClock.sleep(25)
            }
            fail(message)
        }
        main {
            driver = AudioCuePlayer(context)
        }
        fun play(cue: String, restart: Boolean = false) {
            main { driver.execute(AudioCommand.Play(AudioCueType.MUSIC, cue, loop = true, fadeMs = 0,
                restartFromBeginning = restart)) }
            await("Track ready: $cue") { player().playbackState == Player.STATE_READY && player().playWhenReady }
        }
        fun seek(position: Long) {
            main { player().seekTo(position) }
            await("Seek completed") { player().isPlaying && player().currentPosition >= position }
        }
        fun stop(cue: String) { main { driver.execute(AudioCommand.Stop(AudioCueType.MUSIC, cue, fadeMs = 0)) } }
        try {
            play("music_w1_homestead_explore")
            seek(10000)
            stop("music_w1_homestead_explore")
            play("music_w1_combat", restart = true)
            main { assertTrue("First fight starts at beginning", player().currentPosition < 2000) }
            seek(20000)
            stop("music_w1_combat")
            play("music_w1_homestead_explore")
            main { assertTrue("Exploration resumes after combat", player().currentPosition in 10000..18000) }
            main { driver.pauseForBackground() }
            var pausedAt = 0L
            main { pausedAt = player().currentPosition; assertFalse(player().playWhenReady) }
            SystemClock.sleep(150)
            main { assertTrue(kotlin.math.abs(player().currentPosition - pausedAt) < 100); driver.resumeFromBackground() }
            await("Foreground resumes playback") { player().isPlaying }
            stop("music_w1_homestead_explore")
            play("music_w1_combat", restart = true)
            main { assertTrue("Next fight ignores previous combat position", player().currentPosition < 2000) }
            seek(15000)
            play("music_w1_combat", restart = true)
            main { assertTrue("Back-to-back fights restart too", player().currentPosition < 2000) }
            main { driver.resetMusicPlayback() }
            play("music_w1_homestead_explore")
            main { assertTrue("Fresh session clears exploration position", player().currentPosition < 2000) }
        } finally { main { driver.release() } }
    }
}
