package com.example.starborn.domain.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioTrackBufferSizeProvider
import com.example.starborn.core.platform.AudioDriver
import com.example.starborn.core.platform.MusicTransportSnapshot
import com.example.starborn.ui.haptics.Haptics
import java.nio.ByteBuffer
import java.util.EnumMap
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val TAG = "AudioCuePlayer"
private const val MISSING_SOUND_ID = -1
private const val MICRO_FADE_MS = 20L
private const val SHORT_STOP_FADE_MS = 16L
private const val MAX_TRACKED_STREAMS_PER_CUE = 4
private const val AMBIENT_UNDER_MUSIC_SCALE = 0.40f
private const val MUSIC_BUS_MAKEUP_GAIN = 1.50f
private const val AMBIENT_COEXISTENCE_FADE_MS = 450L

private data class PendingShortCue(
    val type: AudioCueType,
    val cueId: String,
    val command: AudioCommand.Play
)

private data class ActiveShortStream(
    val streamId: Int,
    val baseGain: Float,
    val pan: Float,
    val loop: Boolean
)

private fun stereoPanGains(pan: Float): Pair<Float, Float> {
    val p = pan.coerceIn(-1f, 1f)
    if (kotlin.math.abs(p) < 0.005f) return 1f to 1f
    val angle = (p + 1.0) * (Math.PI / 4.0)
    // Normalized so center pan (0f) = 1.0f, full hard pan = 1.0f without clipping SoundPool [0..1]
    val root2 = 1.41421356
    val left = (cos(angle) * root2).toFloat().coerceIn(0f, 1f)
    val right = (sin(angle) * root2).toFloat().coerceIn(0f, 1f)
    return left to right
}

/**
 * Click-free 2-pole (-12 dB/oct) warm analog RC low-pass filter for real-time menu,
 * stasis, and low-HP muffling on streaming ExoPlayer decks.
 */
@OptIn(UnstableApi::class)
private class WarmLowPassAudioProcessor : BaseAudioProcessor() {
    @Volatile
    var muffleAmount: Float = 0f

    @Volatile
    var currentRmsLevel: Float = 0f

    private var currentAlpha: Float = 1f
    private var z1 = FloatArray(2)
    private var z2 = FloatArray(2)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT &&
            inputAudioFormat.channelCount in 1..2 &&
            inputAudioFormat.sampleRate > 0
        ) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val out = replaceOutputBuffer(remaining)
        val muffle = muffleAmount.coerceIn(0f, 1f)
        val sr = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8000f)
        val channels = inputAudioFormat.channelCount.coerceIn(1, 2)

        val targetAlpha = if (muffle <= 0.002f) {
            1f
        } else {
            // Exponentially sweep cutoff from 18,000 Hz down to 860 Hz
            val cutoffHz = 18000f * (860f / 18000f).pow(muffle)
            val rc = (2.0 * Math.PI * cutoffHz / sr).toFloat()
            (rc / (rc + 1f)).coerceIn(0.03f, 1f)
        }

        val gainTrim = MUSIC_BUS_MAKEUP_GAIN
        val bypassFilter = muffle <= 0.002f && currentAlpha >= 0.996f
        val knee = 0.82f
        val headroom = 0.16f
        var sumSq = 0.0
        var count = 0
        while (inputBuffer.remaining() >= channels * 2) {
            if (!bypassFilter) {
                currentAlpha += (targetAlpha - currentAlpha) * 0.0035f
            }
            val a = currentAlpha
            for (ch in 0 until channels) {
                val sample = inputBuffer.short.toFloat()
                val processed = if (bypassFilter) {
                    z1[ch] = sample
                    z2[ch] = sample
                    sample
                } else {
                    val s1 = z1[ch] + a * (sample - z1[ch])
                    val s2 = z2[ch] + a * (s1 - z2[ch])
                    z1[ch] = s1
                    z2[ch] = s2
                    s2
                }
                val norm = (processed / 32768f) * gainTrim
                val absNorm = kotlin.math.abs(norm)
                val limited = if (absNorm <= knee) {
                    norm
                } else {
                    val shaped = knee + headroom * kotlin.math.tanh(((absNorm - knee) / headroom).toDouble()).toFloat()
                    if (norm >= 0f) shaped else -shaped
                }
                sumSq += (limited * limited).toDouble()
                count++
                val scaled = (limited * 32767f).toInt().coerceIn(-32768, 32767)
                out.putShort(scaled.toShort())
            }
        }
        if (count > 0) {
            val rms = (kotlin.math.sqrt(sumSq / count) * 2.35).toFloat().coerceIn(0f, 1f)
            val prev = currentRmsLevel
            currentRmsLevel = if (rms >= prev) prev + (rms - prev) * 0.55f else prev + (rms - prev) * 0.25f
        }
        if (inputBuffer.hasRemaining()) {
            out.put(inputBuffer)
        }
        out.flip()
    }

    override fun onFlush() {
        z1.fill(0f)
        z2.fill(0f)
        currentRmsLevel = 0f
    }

    override fun onReset() {
        z1.fill(0f)
        z2.fill(0f)
        currentAlpha = 1f
        currentRmsLevel = 0f
    }
}

/**
 * Wall-clock gain ramp driven by [SystemClock.uptimeMillis] rather than Android's [ValueAnimator],
 * so OS Accessibility "Remove animations" (`ANIMATOR_DURATION_SCALE = 0`) never snaps music,
 * ambient, or stinger crossfades into 0ms hard audio cuts.
 */
private class MonotonicAudioRamp(
    private val handler: Handler,
    private val durationMs: Long,
    private val onUpdate: (Float) -> Unit,
    private val onEnd: (MonotonicAudioRamp) -> Unit = {},
    private val onCancel: (MonotonicAudioRamp) -> Unit = {}
) {
    private var startUptimeMs: Long = 0L
    private var active = false
    private val tick = object : Runnable {
        override fun run() {
            if (!active) return
            val elapsed = (SystemClock.uptimeMillis() - startUptimeMs).coerceAtLeast(0L)
            val fraction = if (durationMs <= 0L) 1f else (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            onUpdate(fraction)
            if (fraction >= 1f) {
                active = false
                onEnd(this@MonotonicAudioRamp)
            } else {
                handler.postDelayed(this, 16L)
            }
        }
    }

    fun start(): MonotonicAudioRamp {
        if (active) return this
        active = true
        startUptimeMs = SystemClock.uptimeMillis()
        onUpdate(0f)
        if (durationMs <= 0L) {
            active = false
            onUpdate(1f)
            onEnd(this)
        } else {
            handler.postDelayed(tick, 16L)
        }
        return this
    }

    fun cancel() {
        if (!active) return
        active = false
        handler.removeCallbacks(tick)
        onCancel(this)
    }
}

@OptIn(UnstableApi::class)
class AudioCuePlayer(
    private val context: Context,
    preloadCueIds: Collection<String> = emptyList()
) : AudioDriver {

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val soundPool: SoundPool = SoundPool.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .setMaxStreams(16)
        .build()

    private val musicLowPassProcessor = WarmLowPassAudioProcessor()
    private val standbyMusicLowPassProcessor = WarmLowPassAudioProcessor()

    /**
     * Disable ExoPlayer's internal per-player audio focus handling so that dual-deck
     * music crossfades (musicPlayer + standbyMusicPlayer) never steal focus from each
     * other and hard-pause the outgoing deck mid-fade. AudioFocus is managed once at
     * the AudioCuePlayer level below.
     */
    private fun createMusicExoPlayer(processor: WarmLowPassAudioProcessor): ExoPlayer {
        val lowLatencyBufferProvider = DefaultAudioTrackBufferSizeProvider.Builder()
            .setMinPcmBufferDurationUs(40_000)
            .setMaxPcmBufferDurationUs(80_000)
            .setPcmBufferMultiplicationFactor(2)
            .build()
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioTrackBufferSizeProvider(lowLatencyBufferProvider)
                    .setAudioProcessors(arrayOf(processor))
                    .build()
            }
        }
        return ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_GAME)
                    .build(),
                /* handleAudioFocus = */ false
            )
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        if (mediaItemCount > 1 && currentMediaItemIndex == mediaItemCount - 1) {
                            repeatMode = Player.REPEAT_MODE_ONE
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (this@apply === musicPlayer && playbackState == Player.STATE_ENDED && repeatMode == Player.REPEAT_MODE_OFF) {
                            lastEndedMusicCue = currentMusicCue
                        }
                    }
                })
            }
    }

    private fun createAmbientExoPlayer(): ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            androidx.media3.common.AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_GAME)
                .build(),
            /* handleAudioFocus = */ false
        )
        .build()
        .apply {
            addListener(object : Player.Listener {
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    if (mediaItemCount > 1 && currentMediaItemIndex == mediaItemCount - 1) {
                        repeatMode = Player.REPEAT_MODE_ONE
                    }
                }
            })
        }

    private fun createStingerExoPlayer(): ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            androidx.media3.common.AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
                .setUsage(C.USAGE_GAME)
                .build(),
            /* handleAudioFocus = */ false
        )
        .build()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeMusicProcessor = musicLowPassProcessor
    private var inactiveMusicProcessor = standbyMusicLowPassProcessor
    private var musicPlayer: ExoPlayer = createMusicExoPlayer(musicLowPassProcessor)
    private var standbyMusicPlayer: ExoPlayer = createMusicExoPlayer(standbyMusicLowPassProcessor)
    private var outgoingMusicAnimator: MonotonicAudioRamp? = null
    private val musicDips = DuckEnvelope()
    private val ambientDips = DuckEnvelope()
    private val managedBeds = mutableSetOf<String>()
    private var ambientDipGain = 1f
    private var muffleAnimator: MonotonicAudioRamp? = null
    private var transientMusicDuckMultiplier: Float = 1f
    private var currentMuffleAmount: Float = 0f
    private var targetMuffleAmount: Float = 0f
    private var stingerPlayer: ExoPlayer? = null
    private var stingerCueId: String? = null
    private var stingerType: AudioCueType = AudioCueType.UI
    private var stingerBaseGain: Float = 1f
    private var stingerAnimator: MonotonicAudioRamp? = null
    private var resumeStingerAfterBackground: Boolean = false
    private val ambientPlayers = ConcurrentHashMap<String, ExoPlayer>()
    private val ambientBaseGains = ConcurrentHashMap<String, Float>()
    private val ambientAnimators = ConcurrentHashMap<String, MonotonicAudioRamp>()

    private val soundCache = ConcurrentHashMap<String, Int>()
    private val pendingShortCues = ConcurrentHashMap<Int, MutableList<PendingShortCue>>()
    private val activeShortStreams = ConcurrentHashMap<Pair<AudioCueType, String>, MutableList<ActiveShortStream>>()
    private val streamFadeAnimators = ConcurrentHashMap<Int, MonotonicAudioRamp>()
    private val fadeAnimators = EnumMap<AudioCueType, MonotonicAudioRamp>(AudioCueType::class.java)
    private val layerGains = EnumMap<AudioCueType, Float>(AudioCueType::class.java).apply {
        AudioCueType.values().forEach { put(it, 1f) }
    }

    private var currentMusicCue: String? = null
    @Volatile private var lastEndedMusicCue: String? = null
    @Volatile private var overlayPausedMusicCue: String? = null
    private var currentMusicLoopStartMs: Long? = null
    private var currentMusicInLoopBodyOnly: Boolean = false
    private val musicTrackPositions = ConcurrentHashMap<String, Long>()
    private var musicGain: Float = 1f
    private var ambientGain: Float = 1f
    private var focusDuckMultiplier: Float = 1f
    private var hasAudioFocus: Boolean = false
    private var pausedByFocusLoss: Boolean = false
    private var userMusicGain: Float = 1f
    private var userSfxGain: Float = 1f
    private var userVoiceGain: Float = 1f
    private var hapticsEnabled: Boolean = true
    private var pausedForBackground: Boolean = false
    private var resumeMusicAfterBackground: Boolean = false
    private var resumeAmbientAfterBackground: Boolean = false
    private val vibrator: Vibrator? = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (focusChange == AudioManager.AUDIOFOCUS_LOSS) {
                    hasAudioFocus = false
                }
                if (musicPlayer.playWhenReady || ambientPlayers.values.any { it.playWhenReady } || stingerPlayer?.isPlaying == true) {
                    pausedByFocusLoss = true
                }
                musicPlayer.pause()
                standbyMusicPlayer.pause()
                stingerPlayer?.pause()
                ambientPlayers.values.forEach { it.pause() }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                focusDuckMultiplier = 0.3f
                applyStreamingVolumes()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                focusDuckMultiplier = 1f
                applyStreamingVolumes()
                if (pausedByFocusLoss && !pausedForBackground) {
                    pausedByFocusLoss = false
                    if (currentMusicCue != null) {
                        musicPlayer.play()
                    }
                    ambientPlayers.values.forEach { it.play() }
                }
            }
        }
    }

    private val audioFocusRequest: AudioFocusRequest? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener(audioFocusChangeListener, mainHandler)
            .build()
    } else {
        null
    }

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            mainHandler.post {
                val pending = pendingShortCues.remove(sampleId).orEmpty()
                if (status == 0) {
                    pending.forEach { playLoadedShort(sampleId, it.type, it.cueId, it.command) }
                } else {
                    pending.forEach { Log.d(TAG, "Unable to load audio cue '${it.cueId}'") }
                }
            }
        }
        preloadCueIds.forEach { cueId ->
            cueId.trim()
                .lowercase()
                .replace('-', '_')
                .takeIf { it.isNotBlank() && !shouldStreamShortCue(it) }
                ?.let(::ensureSound)
        }
    }

    private fun ensureAppAudioFocus() {
        if (hasAudioFocus) return
        val manager = audioManager ?: return
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
            manager.requestAudioFocus(audioFocusRequest)
        } else {
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        hasAudioFocus = (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
    }

    private fun abandonAppAudioFocus() {
        if (!hasAudioFocus) return
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
            manager.abandonAudioFocusRequest(audioFocusRequest)
        } else {
            @Suppress("DEPRECATION")
            manager.abandonAudioFocus(audioFocusChangeListener)
        }
        hasAudioFocus = false
        pausedByFocusLoss = false
        focusDuckMultiplier = 1f
    }

    private fun effectiveMusicBaseVolume(gain: Float): Float =
        (gain * userMusicGain * focusDuckMultiplier * transientMusicDuckMultiplier).coerceIn(0f, 1f)

    private fun effectiveMusicVolume(gain: Float): Float =
        (effectiveMusicBaseVolume(gain) * (1f - 0.16f * currentMuffleAmount)).coerceIn(0f, 1f)

    private fun effectiveAmbientVolume(cueId: String, gain: Float): Float {
        if (cueId in managedBeds) {
            return (gain * .45f * userMusicGain * focusDuckMultiplier * ambientDipGain).coerceIn(0f, 1f)
        }
        val coexistenceTrim = if (currentMusicCue != null) AMBIENT_UNDER_MUSIC_SCALE else 1f
        return effectiveMusicBaseVolume(gain * coexistenceTrim)
    }

    private fun syncAmbientCoexistenceVolume(fadeMs: Long = AMBIENT_COEXISTENCE_FADE_MS) {
        ambientPlayers.forEach { (cueId, player) ->
            val base = ambientBaseGains[cueId] ?: 1f
            if (cueId in managedBeds) return@forEach
            val targetVol = effectiveAmbientVolume(cueId, base * ambientGain)
            scheduleAmbientCueGain(cueId, player, targetVol, fadeMs, equalPowerIn = false)
        }
    }

    private fun applyStreamingVolumes() {
        musicPlayer.volume = effectiveMusicVolume(musicGain)
        if (stingerAnimator == null) {
            stingerPlayer?.volume = effectiveStingerVolume()
        }
        ambientPlayers.forEach { (cueId, player) ->
            if (!ambientAnimators.containsKey(cueId)) {
                val base = ambientBaseGains[cueId] ?: ambientGain
                player.volume = effectiveAmbientVolume(cueId, base * ambientGain)
            }
        }
    }

    fun play(cueId: String) {
        val normalized = cueId.trim().lowercase().replace('-', '_')
        if (normalized.isBlank()) return
        execute(listOf(AudioCommand.Play(AudioCueType.UI, normalized, loop = false, fadeMs = 0L)))
    }

    fun execute(commands: List<AudioCommand>) {
        commands.forEach { command ->
            when (command) {
                is AudioCommand.Play -> playCommand(command)
                is AudioCommand.Stop -> stopCommand(command)
                is AudioCommand.Duck -> scheduleGain(command.type, command.gain, command.fadeMs)
                is AudioCommand.Restore -> scheduleGain(command.type, 1f, command.fadeMs)
                is AudioCommand.TransientDuck -> triggerTransientDuck(command)
                is AudioCommand.SetMuffle -> scheduleMuffle(command.amount, command.fadeMs)
            }
        }
    }

    private val dipTick = object : Runnable {
        override fun run() {
            val now = android.os.SystemClock.uptimeMillis()
            transientMusicDuckMultiplier = musicDips.gain(now)
            musicPlayer.volume = effectiveMusicVolume(musicGain)
            if (ambientDips.active) {
                ambientDipGain = ambientDips.gain(now)
                setLayerGainImmediate(AudioCueType.AMBIENT, ambientGain)
            }
            if (musicDips.active || ambientDips.active) mainHandler.postDelayed(this, 12L)
        }
    }

    private fun triggerTransientDuck(command: AudioCommand.TransientDuck) {
        val dips = if (command.type == AudioCueType.AMBIENT) ambientDips else musicDips
        dips.add(android.os.SystemClock.uptimeMillis(), command)
        mainHandler.removeCallbacks(dipTick)
        dipTick.run()
    }

    private fun scheduleMuffle(targetAmount: Float, fadeMs: Long) {
        val clamped = targetAmount.coerceIn(0f, 1f)
        if (muffleAnimator != null && kotlin.math.abs(clamped - targetMuffleAmount) < 0.005f) {
            return
        }
        muffleAnimator?.cancel()
        muffleAnimator = null
        targetMuffleAmount = clamped
        val start = currentMuffleAmount
        if (fadeMs <= 0L || kotlin.math.abs(clamped - start) < 0.005f) {
            currentMuffleAmount = clamped
            musicLowPassProcessor.muffleAmount = clamped
            standbyMusicLowPassProcessor.muffleAmount = clamped
            musicPlayer.volume = effectiveMusicVolume(musicGain)
            return
        }
        val mufflingIn = clamped > start
        val anim = MonotonicAudioRamp(
            handler = mainHandler,
            durationMs = fadeMs,
            onUpdate = { frac ->
                val eased = if (mufflingIn) {
                    val inv = 1f - frac
                    1f - inv * inv * inv
                } else {
                    sin(frac.toDouble() * Math.PI / 2.0).toFloat()
                }
                val v = (start + (clamped - start) * eased).coerceIn(0f, 1f)
                currentMuffleAmount = v
                musicLowPassProcessor.muffleAmount = v
                standbyMusicLowPassProcessor.muffleAmount = v
                musicPlayer.volume = effectiveMusicVolume(musicGain)
            },
            onEnd = { ramp ->
                if (muffleAnimator === ramp) muffleAnimator = null
                currentMuffleAmount = clamped
                musicLowPassProcessor.muffleAmount = clamped
                standbyMusicLowPassProcessor.muffleAmount = clamped
                musicPlayer.volume = effectiveMusicVolume(musicGain)
            },
            onCancel = { ramp ->
                if (muffleAnimator === ramp) muffleAnimator = null
            }
        )
        muffleAnimator = anim
        anim.start()
    }

    private fun playCommand(command: AudioCommand.Play) {
        val normalized = command.cueId.trim().lowercase()
        if (normalized.isBlank()) return
        // Dispatch once with the action, even when muted or waiting for SoundPool to load.
        if (pausedForBackground || pausedByFocusLoss) {
            if (command.pulse != null || command.cueId == "sfx_w2_orion_first_breath") return
        }
        command.pulse?.let { Haptics.soundPattern(context, it, hapticsEnabled) }
        triggerHapticIfNeeded(command)
        when (command.type) {
            AudioCueType.MUSIC -> playStreaming(musicPlayer, AudioCueType.MUSIC, normalized, command)
            AudioCueType.AMBIENT -> playAmbientStreaming(normalized, command)
            else -> playShort(command.type, normalized, command)
        }
    }

    private fun stopCommand(command: AudioCommand.Stop) {
        val normalized = command.cueId.trim().lowercase()
        if (normalized.isBlank()) return
        when (command.type) {
            AudioCueType.MUSIC -> stopStreaming(musicPlayer, AudioCueType.MUSIC, command.fadeMs)
            AudioCueType.AMBIENT -> stopAmbientStreaming(normalized, command.fadeMs)
            else -> {
                if (shouldStreamShortCue(normalized)) {
                    stopStingerStreaming(normalized, command.fadeMs)
                    return
                }
                soundCache[normalized]?.let { sampleId ->
                    pendingShortCues.computeIfPresent(sampleId) { _, pending ->
                        pending.filterNot { it.type == command.type && it.cueId == normalized }.toMutableList()
                            .takeIf { it.isNotEmpty() }
                    }
                }
                val key = command.type to normalized
                val streams = activeShortStreams.remove(key).orEmpty()
                val fadeDuration = if (command.fadeMs > 0L) command.fadeMs else SHORT_STOP_FADE_MS
                streams.forEach { stream ->
                    fadeOutAndStopShortStream(command.type, stream, fadeDuration)
                }
            }
        }
    }

    private fun shouldStreamShortCue(cueId: String): Boolean =
        cueId.startsWith("stinger_")

    private fun effectiveStingerVolume(): Float {
        val layerGain = layerGains[stingerType] ?: 1f
        val userGain = userGainForShort(stingerType)
        return (stingerBaseGain * layerGain * userGain * focusDuckMultiplier).coerceIn(0f, 1f)
    }

    private fun playStingerStreaming(type: AudioCueType, cueId: String, command: AudioCommand.Play) {
        val uri = resolveStreamingUri(cueId) ?: return
        ensureAppAudioFocus()
        stingerAnimator?.cancel()
        stingerAnimator = null
        val player = stingerPlayer ?: createStingerExoPlayer().also { stingerPlayer = it }
        stingerCueId = cueId
        stingerType = type
        stingerBaseGain = command.gain.coerceIn(0f, 1f)
        player.stop()
        player.repeatMode = if (command.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        val targetVol = effectiveStingerVolume()
        if (command.fadeMs > 0L) {
            player.volume = 0f
            player.play()
            val anim = MonotonicAudioRamp(
                handler = mainHandler,
                durationMs = command.fadeMs,
                onUpdate = { frac ->
                    stingerPlayer?.volume = (targetVol * frac).coerceIn(0f, 1f)
                },
                onEnd = { ramp ->
                    if (stingerAnimator === ramp) stingerAnimator = null
                    stingerPlayer?.volume = effectiveStingerVolume()
                },
                onCancel = { ramp ->
                    if (stingerAnimator === ramp) stingerAnimator = null
                }
            )
            stingerAnimator = anim
            anim.start()
        } else {
            player.volume = targetVol
            player.play()
        }
    }

    private fun stopStingerStreaming(cueId: String, fadeMs: Long) {
        val player = stingerPlayer ?: return
        if (stingerCueId != cueId) return
        stingerAnimator?.cancel()
        stingerAnimator = null
        val effectiveFadeMs = if (fadeMs > 0L) fadeMs else if (player.volume > 0.001f) SHORT_STOP_FADE_MS else 0L
        if (effectiveFadeMs > 0L) {
            val startVol = player.volume.coerceIn(0f, 1f)
            val anim = MonotonicAudioRamp(
                handler = mainHandler,
                durationMs = effectiveFadeMs,
                onUpdate = { frac ->
                    stingerPlayer?.volume = (startVol * (1f - frac)).coerceIn(0f, 1f)
                },
                onEnd = { ramp ->
                    if (stingerAnimator === ramp) stingerAnimator = null
                    player.volume = 0f
                    player.stop()
                    if (stingerCueId == cueId) stingerCueId = null
                },
                onCancel = { ramp ->
                    if (stingerAnimator === ramp) stingerAnimator = null
                }
            )
            stingerAnimator = anim
            anim.start()
        } else {
            player.volume = 0f
            player.stop()
            stingerCueId = null
        }
    }

    private fun playShort(type: AudioCueType, cueId: String, command: AudioCommand.Play) {
        if (shouldStreamShortCue(cueId)) {
            playStingerStreaming(type, cueId, command)
            return
        }
        val soundId = ensureSound(cueId) ?: return
        playLoadedShort(soundId, type, cueId, command)
    }

    private fun playLoadedShort(
        soundId: Int,
        type: AudioCueType,
        cueId: String,
        command: AudioCommand.Play
    ) {
        val key = type to cueId
        // Only choke/replace an existing stream of the same cue if it is looping.
        // One-shot SFX and rapid retriggers (UI clicks, voice murmurs, combat hits)
        // play polyphonically through SoundPool so active waveforms are never hard-cut mid-cycle.
        if (command.loop) {
            val previous = activeShortStreams.remove(key).orEmpty()
            previous.forEach { fadeOutAndStopShortStream(type, it, SHORT_STOP_FADE_MS) }
        }
        val loopMode = if (command.loop) -1 else 0
        val baseGain = command.gain.coerceIn(0f, 1f)
        val layerGain = layerGains[type] ?: 1f
        val userGain = userGainForShort(type)
        val scaledGain = (baseGain * layerGain * userGain).coerceIn(0f, 1f)
        val streamPriority = when (type) {
            AudioCueType.VOICE -> 3
            AudioCueType.BATTLE, AudioCueType.UI -> 2
            else -> 1
        }
        val pitchRate = command.pitch.coerceIn(0.5f, 2.0f)
        val (panL, panR) = stereoPanGains(command.pan)
        val leftGain = (scaledGain * panL).coerceIn(0f, 1f)
        val rightGain = (scaledGain * panR).coerceIn(0f, 1f)
        val streamId = soundPool.play(soundId, leftGain, rightGain, streamPriority, loopMode, pitchRate)
        if (streamId == 0) {
            queuePendingShort(soundId, type, cueId, command)
            return
        }
        activeShortStreams.compute(key) { _, existing ->
            val list = existing ?: mutableListOf()
            list += ActiveShortStream(streamId = streamId, baseGain = baseGain, pan = command.pan, loop = command.loop)
            while (list.size > MAX_TRACKED_STREAMS_PER_CUE) {
                list.removeAt(0)
            }
            list
        }
    }

    private fun fadeOutAndStopShortStream(
        type: AudioCueType,
        stream: ActiveShortStream,
        fadeMs: Long
    ) {
        streamFadeAnimators.remove(stream.streamId)?.cancel()
        val startVol = (stream.baseGain * (layerGains[type] ?: 1f) * userGainForShort(type)).coerceIn(0f, 1f)
        if (fadeMs <= 0L || startVol <= 0.001f) {
            soundPool.stop(stream.streamId)
            return
        }
        val (panL, panR) = stereoPanGains(stream.pan)
        val animator = MonotonicAudioRamp(
            handler = mainHandler,
            durationMs = fadeMs,
            onUpdate = { frac ->
                val v = (startVol * (1f - frac)).coerceIn(0f, 1f)
                soundPool.setVolume(stream.streamId, (v * panL).coerceIn(0f, 1f), (v * panR).coerceIn(0f, 1f))
            },
            onEnd = {
                streamFadeAnimators.remove(stream.streamId)
                soundPool.stop(stream.streamId)
            },
            onCancel = {
                streamFadeAnimators.remove(stream.streamId)
                soundPool.stop(stream.streamId)
            }
        )
        streamFadeAnimators[stream.streamId] = animator
        animator.start()
    }

    private fun userGainForShort(type: AudioCueType): Float = when (type) {
        AudioCueType.VOICE -> userVoiceGain
        AudioCueType.UI -> userSfxGain * 0.68f
        AudioCueType.BATTLE -> userSfxGain * 0.80f
        else -> userSfxGain
    }

    private fun queuePendingShort(
        soundId: Int,
        type: AudioCueType,
        cueId: String,
        command: AudioCommand.Play
    ) {
        pendingShortCues.compute(soundId) { _, current ->
            val list = current ?: mutableListOf()
            if (list.none { it.type == type && it.cueId == cueId }) {
                list += PendingShortCue(type, cueId, command)
            }
            list
        }
    }

    private fun absoluteMusicPosition(player: ExoPlayer): Long {
        val ls = currentMusicLoopStartMs ?: 0L
        if (ls <= 0L) return player.currentPosition
        val inLoopBody = currentMusicInLoopBodyOnly || (player.mediaItemCount > 1 && player.currentMediaItemIndex == 1)
        return if (inLoopBody) ls + player.currentPosition else player.currentPosition
    }

    private fun playStreaming(player: ExoPlayer, type: AudioCueType, cueId: String, command: AudioCommand.Play) {
        val uri = resolveStreamingUri(cueId) ?: return
        ensureAppAudioFocus()
        cancelFade(type)
        if (type == AudioCueType.MUSIC) {
            val previousCue = currentMusicCue
            val wasPlaying = musicPlayer.isPlaying || musicPlayer.playWhenReady
            if (previousCue != null && previousCue != cueId) {
                musicTrackPositions[previousCue] = absoluteMusicPosition(musicPlayer)
            }
            if (previousCue != null && wasPlaying && musicPlayer.volume > 0.001f) {
                val outFadeMs = if (command.fadeMs > 0L) command.fadeMs else MICRO_FADE_MS
                handOffMusicToStandbyFade(outFadeMs)
            } else {
                musicPlayer.volume = 0f
                musicPlayer.stop()
            }
            val musicWasInactive = previousCue == null
            currentMusicCue = cueId
            lastEndedMusicCue = null
            overlayPausedMusicCue = null
            if (musicWasInactive) {
                syncAmbientCoexistenceVolume()
            }
        } else {
            player.volume = 0f
            player.stop()
        }

        val activePlayer = if (type == AudioCueType.MUSIC) musicPlayer else player
        val loopStartMs = command.loopStartMs?.coerceAtLeast(0L)
        val loopEndMs = command.loopEndMs?.takeIf { it > (loopStartMs ?: 0L) }
        val startPosition = if (type == AudioCueType.MUSIC && command.loop) {
            if (command.restartFromBeginning) musicTrackPositions.remove(cueId)
            if (command.restartFromBeginning) 0L else musicTrackPositions[cueId] ?: 0L
        } else 0L

        if (type == AudioCueType.MUSIC && command.loop && ((loopStartMs ?: 0L) > 0L || loopEndMs != null)) {
            val ls = loopStartMs ?: 0L
            val le = loopEndMs ?: C.TIME_END_OF_SOURCE
            currentMusicLoopStartMs = ls.takeIf { it > 0L }
            if (ls > 0L && startPosition < ls) {
                currentMusicInLoopBodyOnly = false
                val introItem = MediaItem.Builder()
                    .setUri(uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(0L)
                            .setEndPositionMs(ls)
                            .build()
                    )
                    .build()
                val loopItem = MediaItem.Builder()
                    .setUri(uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(ls)
                            .setEndPositionMs(le)
                            .build()
                    )
                    .build()
                activePlayer.setMediaItems(listOf(introItem, loopItem))
                activePlayer.repeatMode = Player.REPEAT_MODE_OFF
            } else {
                currentMusicInLoopBodyOnly = ls > 0L
                val loopItem = MediaItem.Builder()
                    .setUri(uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(ls)
                            .setEndPositionMs(le)
                            .build()
                    )
                    .build()
                activePlayer.setMediaItem(loopItem)
                activePlayer.repeatMode = Player.REPEAT_MODE_ONE
            }
        } else {
            if (type == AudioCueType.MUSIC) {
                currentMusicLoopStartMs = null
                currentMusicInLoopBodyOnly = false
            }
            activePlayer.setMediaItem(MediaItem.fromUri(uri))
            activePlayer.repeatMode = if (command.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        }

        val effectiveInFadeMs = if (command.fadeMs > 0L) command.fadeMs else 0L
        setLayerGainImmediate(type, if (effectiveInFadeMs > 0L) 0f else command.gain)
        activePlayer.prepare()
        if (type == AudioCueType.MUSIC && command.loop) {
            val ls = loopStartMs ?: 0L
            val seekTarget = if (ls > 0L && startPosition >= ls) (startPosition - ls).coerceAtLeast(0L) else startPosition
            activePlayer.seekTo(seekTarget)
        }
        activePlayer.playWhenReady = !pausedForBackground
        if (pausedForBackground) resumeMusicAfterBackground = true
        if (effectiveInFadeMs > 0L) scheduleGain(type, command.gain, effectiveInFadeMs)
    }

    private fun handOffMusicToStandbyFade(fadeMs: Long) {
        outgoingMusicAnimator?.cancel()
        outgoingMusicAnimator = null
        standbyMusicPlayer.volume = 0f
        standbyMusicPlayer.stop()
        standbyMusicPlayer.clearMediaItems()

        val outgoingDeck = musicPlayer
        musicPlayer = standbyMusicPlayer
        standbyMusicPlayer = outgoingDeck
        val outgoingProc = activeMusicProcessor
        activeMusicProcessor = inactiveMusicProcessor
        inactiveMusicProcessor = outgoingProc

        val startVol = outgoingDeck.volume
        if (fadeMs <= 0L || startVol <= 0.001f) {
            outgoingDeck.volume = 0f
            outgoingDeck.stop()
            outgoingDeck.clearMediaItems()
            return
        }
        outgoingMusicAnimator = MonotonicAudioRamp(
            handler = mainHandler,
            durationMs = fadeMs,
            onUpdate = { frac ->
                val halfCos = 0.5 * (1.0 + cos(frac.toDouble() * Math.PI))
                val curve = (halfCos * halfCos).toFloat()
                outgoingDeck.volume = (startVol * curve).coerceIn(0f, 1f)
            },
            onEnd = { ramp ->
                if (outgoingMusicAnimator === ramp) {
                    outgoingMusicAnimator = null
                }
                outgoingDeck.volume = 0f
                outgoingDeck.stop()
                outgoingDeck.clearMediaItems()
            }
        ).start()
    }

    override fun resetMusicPlayback() {
        cancelFade(AudioCueType.MUSIC)
        outgoingMusicAnimator?.cancel()
        outgoingMusicAnimator = null
        musicPlayer.volume = 0f
        musicPlayer.stop()
        musicPlayer.clearMediaItems()
        standbyMusicPlayer.volume = 0f
        standbyMusicPlayer.stop()
        standbyMusicPlayer.clearMediaItems()
        val hadMusic = currentMusicCue != null
        currentMusicCue = null
        lastEndedMusicCue = null
        overlayPausedMusicCue = null
        musicTrackPositions.clear()
        resumeMusicAfterBackground = false
        if (hadMusic) {
            syncAmbientCoexistenceVolume(0L)
        }
    }

    private fun playAmbientStreaming(cueId: String, command: AudioCommand.Play) {
        val uri = resolveStreamingUri(cueId) ?: return
        ensureAppAudioFocus()
        ambientAnimators.remove(cueId)?.cancel()
        if (command.managedBed) managedBeds.add(cueId) else managedBeds.remove(cueId)
        val player = ambientPlayers.getOrPut(cueId) { createAmbientExoPlayer() }
        if (command.retarget && player.mediaItemCount > 0) {
            ambientBaseGains[cueId] = command.gain
            scheduleAmbientCueGain(cueId, player, effectiveAmbientVolume(cueId, command.gain * ambientGain),
                450L, equalPowerIn = false)
            return
        }
        player.volume = 0f
        player.stop()
        val loopStartMs = command.loopStartMs?.coerceAtLeast(0L)
        val loopEndMs = command.loopEndMs?.takeIf { it > (loopStartMs ?: 0L) }
        if (command.loop && ((loopStartMs ?: 0L) > 0L || loopEndMs != null)) {
            val ls = loopStartMs ?: 0L
            val le = loopEndMs ?: C.TIME_END_OF_SOURCE
            if (ls > 0L) {
                val introItem = MediaItem.Builder()
                    .setUri(uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(0L)
                            .setEndPositionMs(ls)
                            .build()
                    )
                    .build()
                val loopItem = MediaItem.Builder()
                    .setUri(uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(ls)
                            .setEndPositionMs(le)
                            .build()
                    )
                    .build()
                player.setMediaItems(listOf(introItem, loopItem))
                player.repeatMode = Player.REPEAT_MODE_OFF
            } else {
                val loopItem = MediaItem.Builder()
                    .setUri(uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(0L)
                            .setEndPositionMs(le)
                            .build()
                    )
                    .build()
                player.setMediaItem(loopItem)
                player.repeatMode = Player.REPEAT_MODE_ONE
            }
        } else {
            player.setMediaItem(MediaItem.fromUri(uri))
            player.repeatMode = if (command.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        }
        val baseGain = command.gain.coerceIn(0f, 1f)
        ambientBaseGains[cueId] = baseGain
        val targetVol = effectiveAmbientVolume(cueId, baseGain * ambientGain)
        val fadeInMs = if (command.fadeMs > 0L) command.fadeMs else MICRO_FADE_MS
        player.volume = 0f
        player.prepare()
        player.playWhenReady = !pausedForBackground
        if (pausedForBackground) resumeAmbientAfterBackground = true
        scheduleAmbientCueGain(cueId, player, targetVol, fadeInMs, equalPowerIn = true)
    }

    private fun stopStreaming(player: ExoPlayer, type: AudioCueType, fadeMs: Long) {
        cancelFade(type)
        if (type == AudioCueType.MUSIC) {
            currentMusicCue?.let { cue ->
                musicTrackPositions[cue] = absoluteMusicPosition(musicPlayer)
            }
            val effectiveFadeMs = if (fadeMs > 0L) fadeMs else if (musicPlayer.volume > 0.001f) MICRO_FADE_MS else 0L
            if (effectiveFadeMs > 0L && (musicPlayer.isPlaying || musicPlayer.playWhenReady)) {
                handOffMusicToStandbyFade(effectiveFadeMs)
            } else {
                musicPlayer.volume = 0f
                musicPlayer.stop()
            }
            val hadMusic = currentMusicCue != null
            currentMusicCue = null
            lastEndedMusicCue = null
            overlayPausedMusicCue = null
            currentMusicLoopStartMs = null
            currentMusicInLoopBodyOnly = false
            musicGain = 0f
            if (hadMusic) {
                syncAmbientCoexistenceVolume()
            }
            return
        }
        val effectiveFadeMs = if (fadeMs > 0L) fadeMs else if (player.volume > 0.001f) MICRO_FADE_MS else 0L
        if (effectiveFadeMs > 0L) {
            scheduleGain(type, 0f, effectiveFadeMs) {
                player.volume = 0f
                player.stop()
            }
        } else {
            player.volume = 0f
            player.stop()
            setLayerGainImmediate(type, 0f)
        }
    }

    private fun stopAmbientStreaming(cueId: String, fadeMs: Long) {
        val player = ambientPlayers[cueId] ?: return
        ambientAnimators.remove(cueId)?.cancel()
        val effectiveFadeMs = if (fadeMs > 0L) fadeMs else if (player.volume > 0.001f) MICRO_FADE_MS else 0L
        scheduleAmbientCueGain(cueId, player, 0f, effectiveFadeMs, equalPowerIn = false) {
            player.volume = 0f
            player.stop()
            player.release()
            ambientPlayers.remove(cueId)
            ambientBaseGains.remove(cueId)
            managedBeds.remove(cueId)
        }
    }

    override fun release() {
        mainHandler.removeCallbacks(dipTick)
        abandonAppAudioFocus()
        streamFadeAnimators.values.toList().forEach(MonotonicAudioRamp::cancel)
        streamFadeAnimators.clear()
        soundPool.release()
        outgoingMusicAnimator?.cancel()
        outgoingMusicAnimator = null
        musicPlayer.release()
        standbyMusicPlayer.release()
        stingerAnimator?.cancel()
        stingerAnimator = null
        stingerPlayer?.stop()
        stingerPlayer?.release()
        stingerPlayer = null
        stingerCueId = null
        ambientAnimators.values.toList().forEach(MonotonicAudioRamp::cancel)
        ambientAnimators.clear()
        ambientPlayers.values.forEach { player ->
            player.stop()
            player.release()
        }
        ambientPlayers.clear()
        ambientBaseGains.clear()
        managedBeds.clear()
        fadeAnimators.values.toList().forEach(MonotonicAudioRamp::cancel)
        fadeAnimators.clear()
        soundCache.clear()
        pendingShortCues.clear()
        activeShortStreams.clear()
    }

    fun pauseForBackground() {
        if (pausedForBackground) return
        pausedForBackground = true
        // Phone calls fire AUDIOFOCUS_LOSS_TRANSIENT before onStop/pauseForBackground,
        // so playWhenReady may already be false while pausedByFocusLoss is true.
        resumeMusicAfterBackground = (musicPlayer.playWhenReady || pausedByFocusLoss) && currentMusicCue != null
        resumeAmbientAfterBackground = ambientPlayers.values.any { it.playWhenReady } || (pausedByFocusLoss && ambientPlayers.isNotEmpty())
        resumeStingerAfterBackground = stingerPlayer?.isPlaying == true
        musicPlayer.pause()
        standbyMusicPlayer.pause()
        stingerPlayer?.pause()
        ambientPlayers.values.forEach { it.pause() }
        soundPool.autoPause()
        abandonAppAudioFocus()
    }

    fun resumeFromBackground() {
        if (!pausedForBackground) return
        pausedForBackground = false
        val shouldResumeAudio = (resumeMusicAfterBackground && currentMusicCue != null) ||
            resumeAmbientAfterBackground ||
            resumeStingerAfterBackground
        if (shouldResumeAudio) {
            ensureAppAudioFocus()
        }
        if (shouldResumeAudio && !hasAudioFocus) {
            // Focus is still held (e.g., returned to game while still on a call);
            // wait for AUDIOFOCUS_GAIN to resume automatically when the call ends.
            pausedByFocusLoss = true
        } else {
            if (resumeMusicAfterBackground && currentMusicCue != null) {
                musicPlayer.play()
            }
            if (resumeAmbientAfterBackground) {
                ambientPlayers.values.forEach { it.play() }
            }
            if (resumeStingerAfterBackground) {
                stingerPlayer?.play()
            }
        }
        soundPool.autoResume()
        resumeMusicAfterBackground = false
        resumeAmbientAfterBackground = false
        resumeStingerAfterBackground = false
    }

    private fun scheduleGain(type: AudioCueType, targetGain: Float, durationMs: Long, onComplete: (() -> Unit)? = null) {
        val clampedTarget = targetGain.coerceIn(0f, 1f)
        val start = currentGain(type)
        if (durationMs <= 0L) {
            cancelFade(type)
            setLayerGainImmediate(type, clampedTarget)
            onComplete?.invoke()
            return
        }
        if (start == clampedTarget) {
            cancelFade(type)
            onComplete?.invoke()
            return
        }
        val equalPower = type == AudioCueType.MUSIC || type == AudioCueType.AMBIENT
        val animator = MonotonicAudioRamp(
            handler = mainHandler,
            durationMs = durationMs,
            onUpdate = { frac ->
                val curve = if (equalPower) {
                    if (clampedTarget >= start) sin(frac.toDouble() * Math.PI / 2.0).toFloat()
                    else (1.0 - cos(frac.toDouble() * Math.PI / 2.0)).toFloat()
                } else {
                    frac
                }
                val gain = (start + (clampedTarget - start) * curve).coerceIn(0f, 1f)
                setLayerGainImmediate(type, gain)
            },
            onEnd = { ramp ->
                if (fadeAnimators[type] === ramp) {
                    fadeAnimators.remove(type)
                }
                setLayerGainImmediate(type, clampedTarget)
                onComplete?.invoke()
            },
            onCancel = { ramp ->
                if (fadeAnimators[type] === ramp) {
                    fadeAnimators.remove(type)
                }
            }
        )
        cancelFade(type)
        fadeAnimators[type] = animator
        animator.start()
    }

    private fun cancelFade(type: AudioCueType) {
        fadeAnimators.remove(type)?.cancel()
    }

    private fun currentGain(type: AudioCueType): Float = when (type) {
        AudioCueType.MUSIC -> musicGain
        AudioCueType.AMBIENT -> ambientGain
        else -> layerGains[type] ?: 1f
    }

    private fun setLayerGainImmediate(type: AudioCueType, gain: Float) {
        val clamped = gain.coerceIn(0f, 1f)
        layerGains[type] = clamped
        when (type) {
            AudioCueType.MUSIC -> {
                musicGain = clamped
                musicPlayer.volume = effectiveMusicVolume(clamped)
            }
            AudioCueType.AMBIENT -> {
                ambientGain = clamped
                ambientPlayers.forEach { (cueId, player) ->
                    if (!ambientAnimators.containsKey(cueId)) {
                        val base = ambientBaseGains[cueId] ?: 1f
                        player.volume = effectiveAmbientVolume(cueId, base * clamped)
                    }
                }
            }
            else -> activeShortStreams.forEach { (key, streams) ->
                if (key.first == type) {
                    val userGain = userGainForShort(type)
                    streams.forEach { stream ->
                        if (!streamFadeAnimators.containsKey(stream.streamId)) {
                            val scaled = (stream.baseGain * clamped * userGain).coerceIn(0f, 1f)
                            val (panL, panR) = stereoPanGains(stream.pan)
                            soundPool.setVolume(stream.streamId, (scaled * panL).coerceIn(0f, 1f), (scaled * panR).coerceIn(0f, 1f))
                        }
                    }
                }
            }
        }
    }

    private val assetAudioFiles: Map<String, String> by lazy {
        runCatching {
            context.assets.list("audio").orEmpty().associateBy { fileName ->
                fileName.substringBeforeLast('.').lowercase()
            }
        }.getOrDefault(emptyMap())
    }

    private fun resolveAssetAudioPath(name: String): String? {
        val fileName = assetAudioFiles[name.lowercase()] ?: return null
        return "audio/$fileName"
    }

    fun hasCue(cueId: String): Boolean {
        val normalized = cueId.trim().lowercase().replace('-', '_')
        if (normalized.isBlank()) return false
        return resolveAssetAudioPath(normalized) != null ||
            resolveRawResourceId(normalized, logMissing = false) != 0
    }

    fun currentMusicPositionMs(expectedCueId: String? = null): Long? {
        val activeCue = currentMusicCue ?: return null
        if (expectedCueId != null) {
            val expected = expectedCueId.trim().lowercase().replace('-', '_')
            if (activeCue != expected) return null
        }
        if (!musicPlayer.isPlaying && !musicPlayer.playWhenReady) return null
        return absoluteMusicPosition(musicPlayer).coerceAtLeast(0L)
    }

    fun restartCurrentMusicFromStart(expectedCueId: String? = null) {
        val activeCue = currentMusicCue ?: return
        if (expectedCueId != null) {
            val expected = expectedCueId.trim().lowercase().replace('-', '_')
            if (activeCue != expected) return
        }
        musicTrackPositions[activeCue] = 0L
        if (musicPlayer.mediaItemCount > 1) {
            musicPlayer.seekTo(0, 0L)
            musicPlayer.repeatMode = Player.REPEAT_MODE_OFF
            currentMusicInLoopBodyOnly = false
        } else {
            musicPlayer.seekTo(0L)
        }
        if (!pausedForBackground && !pausedByFocusLoss) {
            musicPlayer.play()
        }
    }

    fun setMusicPausedForOverlay(paused: Boolean, expectedCueId: String? = null) {
        val runOnMain = Runnable {
            val activeCue = currentMusicCue ?: return@Runnable
            if (expectedCueId != null) {
                val expected = expectedCueId.trim().lowercase().replace('-', '_')
                if (activeCue != expected) return@Runnable
            }
            if (paused) {
                overlayPausedMusicCue = activeCue
                musicPlayer.pause()
            } else {
                if (overlayPausedMusicCue == activeCue) overlayPausedMusicCue = null
                if (!pausedForBackground && !pausedByFocusLoss) {
                    if (musicPlayer.playbackState == Player.STATE_ENDED) {
                        lastEndedMusicCue = null
                        musicPlayer.seekTo(0L)
                    }
                    musicPlayer.play()
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) runOnMain.run() else mainHandler.post(runOnMain)
    }

    override fun setMusicPaused(paused: Boolean, expectedCueId: String?) {
        setMusicPausedForOverlay(paused, expectedCueId)
    }

    override fun seekMusicTo(positionMs: Long, expectedCueId: String?) {
        val runOnMain = Runnable {
            val activeCue = currentMusicCue ?: return@Runnable
            if (expectedCueId != null) {
                val expected = expectedCueId.trim().lowercase().replace('-', '_')
                if (activeCue != expected) return@Runnable
            }
            val rawDuration = musicPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET }
            val clamped = if (rawDuration != null) {
                positionMs.coerceIn(0L, (rawDuration - 200L).coerceAtLeast(0L))
            } else {
                positionMs.coerceAtLeast(0L)
            }
            musicTrackPositions[activeCue] = clamped
            lastEndedMusicCue = null
            val ls = currentMusicLoopStartMs ?: 0L
            if (ls > 0L && musicPlayer.mediaItemCount > 1) {
                if (clamped < ls) {
                    currentMusicInLoopBodyOnly = false
                    musicPlayer.seekTo(0, clamped)
                } else {
                    currentMusicInLoopBodyOnly = true
                    musicPlayer.seekTo(1, clamped - ls)
                }
            } else {
                val relative = if (currentMusicInLoopBodyOnly && ls > 0L) (clamped - ls).coerceAtLeast(0L) else clamped
                musicPlayer.seekTo(relative)
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) runOnMain.run() else mainHandler.post(runOnMain)
    }

    override fun musicTransportSnapshot(expectedCueId: String?): MusicTransportSnapshot? {
        if (Looper.myLooper() != Looper.getMainLooper()) return null
        val activeCue = currentMusicCue ?: return null
        if (expectedCueId != null) {
            val expected = expectedCueId.trim().lowercase().replace('-', '_')
            if (activeCue != expected) return null
        }
        val state = musicPlayer.playbackState
        val rawDuration = musicPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET }
        val pos = absoluteMusicPosition(musicPlayer).coerceAtLeast(0L)
        val ended = (state == Player.STATE_ENDED && musicPlayer.repeatMode == Player.REPEAT_MODE_OFF) ||
            lastEndedMusicCue == activeCue
        val paused = !ended && (overlayPausedMusicCue == activeCue || (!musicPlayer.playWhenReady && state != Player.STATE_IDLE))
        return MusicTransportSnapshot(
            cueId = activeCue,
            positionMs = if (ended && rawDuration != null) rawDuration else pos,
            durationMs = rawDuration,
            isPlaying = !ended && !paused && (musicPlayer.isPlaying || musicPlayer.playWhenReady),
            isPaused = paused,
            isEnded = ended,
            outputLevel = if (ended || paused || !musicPlayer.isPlaying) 0f else activeMusicProcessor.currentRmsLevel.coerceIn(0f, 1f)
        )
    }

    private fun ensureSound(name: String): Int? {
        val cached = soundCache[name]
        if (cached != null) {
            return cached.takeUnless { it == MISSING_SOUND_ID }
        }
        val resId = resolveRawResourceId(name, logMissing = false)
        if (resId != 0) {
            val loadedId = soundPool.load(context, resId, /*priority*/ 1)
            soundCache[name] = loadedId
            return loadedId
        }
        val assetPath = resolveAssetAudioPath(name)
        if (assetPath != null) {
            val loadedId = runCatching {
                context.assets.openFd(assetPath).use { afd ->
                    soundPool.load(afd, /*priority*/ 1)
                }
            }.getOrNull()
            if (loadedId != null && loadedId != 0) {
                soundCache[name] = loadedId
                return loadedId
            }
        }
        Log.d(TAG, "Missing audio cue resource for '$name'")
        soundCache[name] = MISSING_SOUND_ID
        return null
    }

    private fun resolveRawResourceId(name: String, logMissing: Boolean = true): Int {
        val resId = context.resources.getIdentifier(name, "raw", context.packageName)
        if (resId == 0 && logMissing) {
            Log.d(TAG, "Missing audio cue resource for '$name'")
        }
        return resId
    }

    @UnstableApi
    private fun resolveStreamingUri(name: String): android.net.Uri? {
        val assetPath = resolveAssetAudioPath(name)
        if (assetPath != null) {
            return android.net.Uri.parse("asset:///$assetPath")
        }
        val resId = resolveRawResourceId(name)
        if (resId == 0) return null
        return RawResourceDataSource.buildRawResourceUri(resId)
    }

    private fun perceptualGain(sliderValue: Float): Float {
        val clamped = sliderValue.coerceIn(0f, 1f)
        return clamped * clamped
    }

    fun setUserMusicGain(gain: Float) {
        userMusicGain = perceptualGain(gain)
        applyStreamingVolumes()
    }

    private fun scheduleAmbientCueGain(
        cueId: String,
        player: ExoPlayer,
        targetVolume: Float,
        durationMs: Long,
        equalPowerIn: Boolean,
        onComplete: (() -> Unit)? = null
    ) {
        // Fade the room layer independently so a mid-fade dip, mute or focus change takes effect.
        val managed = cueId in managedBeds
        val scale = if (managed) effectiveAmbientVolume(cueId, ambientGain) else 1f
        val start = if (scale > 0f) (player.volume / scale).coerceIn(0f, 1f) else 0f
        val clampedTarget = if (managed && onComplete == null) {
            ambientBaseGains.getValue(cueId).coerceIn(0f, 1f)
        } else targetVolume.coerceIn(0f, 1f)
        fun volume(gain: Float) = if (managed) effectiveAmbientVolume(cueId, gain * ambientGain) else gain
        if (durationMs <= 0L || start == clampedTarget) {
            player.volume = volume(clampedTarget)
            onComplete?.invoke()
            return
        }
        val animator = MonotonicAudioRamp(
            handler = mainHandler,
            durationMs = durationMs,
            onUpdate = { frac ->
                val curve = if (equalPowerIn) {
                    sin(frac.toDouble() * Math.PI / 2.0).toFloat()
                } else {
                    (1.0 - cos(frac.toDouble() * Math.PI / 2.0)).toFloat()
                }
                val vol = (start + (clampedTarget - start) * curve).coerceIn(0f, 1f)
                ambientPlayers[cueId]?.volume = volume(vol)
            },
            onEnd = { ramp ->
                ambientAnimators.remove(cueId, ramp)
                ambientPlayers[cueId]?.volume = volume(clampedTarget)
                onComplete?.invoke()
            },
            onCancel = { ramp ->
                ambientAnimators.remove(cueId, ramp)
            }
        )
        ambientAnimators[cueId] = animator
        animator.start()
    }

    fun setUserSfxGain(gain: Float) {
        userSfxGain = perceptualGain(gain)
        if (stingerType != AudioCueType.VOICE && stingerAnimator == null) {
            stingerPlayer?.volume = effectiveStingerVolume()
        }
        activeShortStreams.forEach { (key, streams) ->
            if (key.first != AudioCueType.MUSIC && key.first != AudioCueType.AMBIENT && key.first != AudioCueType.VOICE) {
                val layerGain = layerGains[key.first] ?: 1f
                streams.forEach { stream ->
                    if (!streamFadeAnimators.containsKey(stream.streamId)) {
                        val scaled = (stream.baseGain * layerGain * userGainForShort(key.first)).coerceIn(0f, 1f)
                        val (panL, panR) = stereoPanGains(stream.pan)
                        soundPool.setVolume(stream.streamId, (scaled * panL).coerceIn(0f, 1f), (scaled * panR).coerceIn(0f, 1f))
                    }
                }
            }
        }
    }

    fun setUserVoiceGain(gain: Float) {
        userVoiceGain = perceptualGain(gain)
        if (stingerType == AudioCueType.VOICE && stingerAnimator == null) {
            stingerPlayer?.volume = effectiveStingerVolume()
        }
        activeShortStreams.forEach { (key, streams) ->
            if (key.first == AudioCueType.VOICE) {
                val layerGain = layerGains[AudioCueType.VOICE] ?: 1f
                streams.forEach { stream ->
                    if (!streamFadeAnimators.containsKey(stream.streamId)) {
                        val scaled = (stream.baseGain * layerGain * userVoiceGain).coerceIn(0f, 1f)
                        val (panL, panR) = stereoPanGains(stream.pan)
                        soundPool.setVolume(stream.streamId, (scaled * panL).coerceIn(0f, 1f), (scaled * panR).coerceIn(0f, 1f))
                    }
                }
            }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        hapticsEnabled = enabled
    }

    fun triggerHapticSample() {
        performHapticPulse()
    }

    private fun triggerHapticIfNeeded(command: AudioCommand.Play) {
        if (!command.triggerHaptic || !hapticsEnabled) return
        when (command.cueId) {
            "sfx_ui_item_pickup" -> Haptics.confirmRise(context)
            "sfx_ui_equip_item" -> Haptics.mechanicalClick(context)
            "sfx_ui_menu_open", "sfx_ui_cancel", "sfx_ui_button_click", "sfx_ui_tab_switch" ->
                Haptics.microTick(context, scale = 0.30f)
            else -> performHapticPulse()
        }
    }

    private fun performHapticPulse() {
        if (!hapticsEnabled) return
        Haptics.lightImpact(context, intensity = 0.72f, enabledOverride = hapticsEnabled)
    }

    override fun execute(command: AudioCommand) {
        execute(listOf(command))
    }

    override fun setUserGain(type: AudioCueType, gain: Float) {
        when (type) {
            AudioCueType.MUSIC, AudioCueType.AMBIENT -> setUserMusicGain(gain)
            AudioCueType.VOICE -> setUserVoiceGain(gain)
            AudioCueType.UI, AudioCueType.BATTLE -> setUserSfxGain(gain)
        }
    }
}
