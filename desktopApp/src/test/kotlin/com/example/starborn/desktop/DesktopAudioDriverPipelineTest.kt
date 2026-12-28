package com.example.starborn.desktop

import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class DesktopAudioDriverPipelineTest {

    private lateinit var assetProvider: DesktopAssetProvider
    private lateinit var driver: DesktopAudioDriver

    @Before
    fun setUp() {
        assetProvider = DesktopAssetProvider()
        driver = DesktopAudioDriver(assetProvider, prewarmDefaults = true, clipFactory = { TestAudioClip().clip })
    }

    @After
    fun tearDown() {
        driver.release()
    }

    @Test fun twoManagedBedsCanLoadTogetherAndRetargetWithoutRestart() {
        driver.release()
        val clips = java.util.concurrent.CopyOnWriteArrayList<TestAudioClip>()
        driver = DesktopAudioDriver(assetProvider, prewarmDefaults = false, clipFactory = {
            TestAudioClip().also { clips.add(it) }.clip
        })
        val shore = AudioCommand.Play(AudioCueType.AMBIENT, "amb_w2_tideglass_shore",
            loop = true, fadeMs = 0, gain = .64f, managedBed = true)
        val cave = shore.copy(cueId = "amb_cave_drips", gain = .33f)
        driver.execute(shore)
        driver.execute(cave)
        await { listOf(shore, cave).all { driver.isPlaying(it.type, it.cueId) } }
        driver.execute(shore.copy(gain = .23f, retarget = true))
        driver.execute(AudioCommand.Stop(cave.type, cave.cueId, 0))
        await { clips.count { it.running } == 1 && clips.single { it.running }.gain.value < -19f }
        assertEquals(2, clips.size)
        assertTrue(driver.isPlaying(shore.type, shore.cueId))
    }

    @Test fun npcMurmurAssetsDecodeAndStartWithPitch() {
        for (cue in listOf("voice_murmur_male_01", "voice_murmur_female_01", "voice_murmur_nova_01", "voice_murmur_zeke_01", "voice_murmur_machine_01")) {
            driver.execute(AudioCommand.Play(AudioCueType.VOICE, cue, pitch = .9f))
            await { driver.isPlaying(AudioCueType.VOICE, cue) }
        }
    }

    @Test
    fun explorationResumesCombatRestartsAndSessionResetClearsPositions() {
        driver.release()
        val clips = java.util.concurrent.CopyOnWriteArrayList<TestAudioClip>()
        driver = DesktopAudioDriver(assetProvider, prewarmDefaults = false, clipFactory = {
            TestAudioClip().also { clips.add(it) }.clip
        })
        fun play(cue: String, restart: Boolean = false): TestAudioClip {
            val count = clips.size
            driver.execute(AudioCommand.Play(AudioCueType.MUSIC, cue, loop = true, fadeMs = 0,
                restartFromBeginning = restart))
            await { clips.size > count && driver.isPlaying(AudioCueType.MUSIC, cue) && clips.last().running }
            return clips.last()
        }
        fun stop(cue: String) {
            driver.execute(AudioCommand.Stop(AudioCueType.MUSIC, cue, fadeMs = 0))
            await { !driver.isPlaying(AudioCueType.MUSIC, cue) }
        }
        val exploration = play("music_title_theme")
        exploration.positionMicros = 12_000_000L
        stop("music_title_theme")
        val battle = play("music_w1_combat", restart = true)
        assertEquals(0L, battle.positionMicros)
        battle.positionMicros = 8_000_000L
        stop("music_w1_combat")
        val returned = play("music_title_theme")
        assertEquals(12_000_000L, returned.positionMicros)
        driver.setBackgroundPaused(true)
        await { !returned.running }
        driver.setBackgroundPaused(false)
        await { returned.running }
        assertEquals(12_000_000L, returned.positionMicros)
        stop("music_title_theme")
        val nextBattle = play("music_w1_combat", restart = true)
        assertEquals(0L, nextBattle.positionMicros)
        nextBattle.positionMicros = 5_000_000L
        val restarted = play("music_w1_combat", restart = true)
        assertTrue(nextBattle.closed)
        assertEquals(0L, restarted.positionMicros)
        driver.resetMusicPlayback()
        val fresh = play("music_title_theme")
        assertEquals(0L, fresh.positionMicros)
    }

    @Test
    fun prewarmLoadsCommonSfxCuesIntoPcmCache() {
        // Allow background prewarm worker a brief moment to process the cues
        val deadline = System.currentTimeMillis() + 3000L
        while (System.currentTimeMillis() < deadline && !listOf("ui_click", "ui_room_move", "sfx_ui_button_click").all(driver::isPcmCached)) {
            Thread.sleep(50)
        }
        assertTrue("ui_click should be cached in PCM cache", driver.isPcmCached("ui_click"))
        assertTrue("ui_room_move should be cached in PCM cache", driver.isPcmCached("ui_room_move"))
        assertTrue("sfx_ui_button_click should be cached in PCM cache", driver.isPcmCached("sfx_ui_button_click"))
    }

    @Test
    fun musicPlaybackAndSmoothCrossfade() {
        // 1. Start initial music track
        driver.execute(AudioCommand.Play(AudioCueType.MUSIC, "music_title_theme", loop = true, fadeMs = 100))

        val deadline1 = System.currentTimeMillis() + 3000L
        while (System.currentTimeMillis() < deadline1 && !driver.isPlaying(AudioCueType.MUSIC, "music_title_theme")) {
            Thread.sleep(50)
        }
        assertTrue("music_title_theme should be active and playing", driver.isPlaying(AudioCueType.MUSIC, "music_title_theme"))

        // 2. Play a second music track, initiating crossfade
        driver.execute(AudioCommand.Play(AudioCueType.MUSIC, "music_shop_cozy", loop = true, fadeMs = 200))

        // First track should immediately be removed from active cues
        val deadline2 = System.currentTimeMillis() + 3000L
        while (System.currentTimeMillis() < deadline2 && !driver.isPlaying(AudioCueType.MUSIC, "music_shop_cozy")) {
            Thread.sleep(50)
        }
        assertTrue("music_shop_cozy should be active and playing", driver.isPlaying(AudioCueType.MUSIC, "music_shop_cozy"))
        assertFalse("music_title_theme should no longer be active", driver.activeCues(AudioCueType.MUSIC).contains("music_title_theme"))

        // 3. Wait for fade-out of previous track to conclude
        val deadline3 = System.currentTimeMillis() + 2000L
        while (System.currentTimeMillis() < deadline3 && driver.fadingOutCount() > 0) {
            Thread.sleep(50)
        }
        assertEquals("Outgoing tracks must be stopped and unlinked after fade completion", 0, driver.fadingOutCount())
    }

    @Test
    fun stopCueWithFadeGracefullyCompletes() {
        driver.execute(AudioCommand.Play(AudioCueType.AMBIENT, "amb_vent", loop = true, fadeMs = 50))
        val deadline1 = System.currentTimeMillis() + 3000L
        while (System.currentTimeMillis() < deadline1 && !driver.isPlaying(AudioCueType.AMBIENT, "amb_vent")) {
            Thread.sleep(50)
        }
        assertTrue("amb_vent should be playing", driver.isPlaying(AudioCueType.AMBIENT, "amb_vent"))

        driver.execute(AudioCommand.Stop(AudioCueType.AMBIENT, "amb_vent", fadeMs = 150))
        val deadlineUnlist = System.currentTimeMillis() + 2000L
        while (System.currentTimeMillis() < deadlineUnlist && driver.activeCues(AudioCueType.AMBIENT).contains("amb_vent")) {
            Thread.sleep(25)
        }
        assertFalse("amb_vent should be unlisted from active cues", driver.activeCues(AudioCueType.AMBIENT).contains("amb_vent"))

        val deadline2 = System.currentTimeMillis() + 2000L
        while (System.currentTimeMillis() < deadline2 && driver.fadingOutCount() > 0) {
            Thread.sleep(50)
        }
        assertEquals("Fading out clips must be completely released", 0, driver.fadingOutCount())
    }

    @Test
    fun crossingFootstepsSurviveMusicOffButRespectMasterMute() {
        driver.release()
        val clips = java.util.concurrent.CopyOnWriteArrayList<TestAudioClip>()
        driver = DesktopAudioDriver(assetProvider, prewarmDefaults = false, clipFactory = {
            TestAudioClip().also { clips.add(it) }.clip
        })
        driver.execute(AudioCommand.Play(AudioCueType.MUSIC, "music_nova_theme", loop = true, fadeMs = 0))
        await { driver.isPlaying(AudioCueType.MUSIC, "music_nova_theme") }
        val music = clips.first()
        driver.setUserGain(AudioCueType.MUSIC, 0f)
        await { music.gain.value == music.gain.minimum }
        driver.execute(AudioCommand.Play(AudioCueType.UI, "sfx_w6_four_steps", fadeMs = 0))
        await { clips.size >= 2 && clips.last().running }
        val steps = clips.last()
        assertTrue(steps.gain.value > steps.gain.minimum)
        driver.setMuted(true)
        await { steps.gain.value == steps.gain.minimum }
        assertTrue(steps.running)
    }

    @Test
    fun masterMuteTogglesInstantlyWithoutInterruptingActiveClips() {
        driver.release()
        val output = TestAudioClip()
        driver = DesktopAudioDriver(assetProvider, prewarmDefaults = false, clipFactory = { output.clip })
        driver.execute(AudioCommand.Play(AudioCueType.AMBIENT, "amb_vent", loop = true, fadeMs = 0))
        await { driver.isPlaying(AudioCueType.AMBIENT, "amb_vent") }
        driver.setMasterGain(0.5f)
        assertEquals(-6.02f, output.gain.value, .1f)
        driver.setMuted(true)
        assertEquals(output.gain.minimum, output.gain.value, .01f)
        assertTrue(output.running)
        driver.setMuted(false)
        assertEquals(-6.02f, output.gain.value, .1f)
        driver.setMasterGain(1f)
        assertEquals(0f, output.gain.value, .01f)
    }

    @Test
    fun stoppingMusicWhileItLoadsCannotStartItAfterwards() {
        driver.release()
        val loading = java.util.concurrent.CountDownLatch(1)
        val finishLoading = java.util.concurrent.CountDownLatch(1)
        val output = TestAudioClip()
        val requests = java.util.concurrent.atomic.AtomicInteger()
        driver = DesktopAudioDriver(assetProvider, prewarmDefaults = false, clipFactory = {
            if (requests.incrementAndGet() == 1) {
                loading.countDown()
                check(finishLoading.await(5, java.util.concurrent.TimeUnit.SECONDS))
                output.clip
            } else TestAudioClip().clip
        })
        try {
            driver.execute(AudioCommand.Play(AudioCueType.MUSIC, "music_title_theme", loop = true))
            assertTrue(loading.await(3, java.util.concurrent.TimeUnit.SECONDS))
            driver.execute(AudioCommand.Stop(AudioCueType.MUSIC, "music_title_theme"))
            // Ambience shares the command worker, so playback proves Stop has been processed.
            driver.execute(AudioCommand.Play(AudioCueType.AMBIENT, "amb_vent", loop = true))
            await { driver.isPlaying(AudioCueType.AMBIENT, "amb_vent") }
            finishLoading.countDown()
            await { output.closed }
            assertFalse(driver.isPlaying(AudioCueType.MUSIC, "music_title_theme"))
        } finally { finishLoading.countDown() }
    }

    private fun await(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5000L
        while (!condition() && System.currentTimeMillis() < deadline) Thread.sleep(10)
        assertTrue("Audio command did not complete", condition())
    }
}
