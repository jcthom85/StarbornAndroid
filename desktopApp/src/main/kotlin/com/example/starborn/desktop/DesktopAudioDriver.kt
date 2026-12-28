package com.example.starborn.desktop

import com.example.starborn.domain.audio.SoundPulse
import com.example.starborn.domain.audio.DuckEnvelope
import com.example.starborn.core.platform.AssetProvider
import com.example.starborn.core.platform.AudioDriver
import com.example.starborn.core.platform.MusicTransportSnapshot
import com.example.starborn.domain.audio.*
import java.io.BufferedInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import javax.sound.sampled.*
import kotlin.math.log10
import kotlin.math.min

/**
 * High-performance desktop audio driver.
 * - Streams long MUSIC and AMBIENT MP3/WAV/OGG tracks via 4 KB SourceDataLine chunks (~20 KB RAM vs ~42 MB full-PCM Clip buffers).
 * - Dedicated music/ambience worker prevents track changes from blocking UI and battle SFX.
 * - Dedicated SFX worker + in-memory PCM cache + 4-voice polyphony for zero-latency UI, combat, and resampled voice cues.
 * - Seamless equal-power crossfading for music and ambience with track-position memory and gapless loop points.
 */
class DesktopAudioDriver private constructor(
    private val assetProvider: AssetProvider,
    prewarmDefaults: Boolean,
    private val customClipFactory: ((AudioFormat) -> Clip)?,
    private val customStreamLineFactory: ((AudioFormat) -> SourceDataLine)?
) : AudioDriver {

    constructor(
        assetProvider: AssetProvider,
        prewarmDefaults: Boolean = true,
        clipFactory: ((AudioFormat) -> Clip)? = null
    ) : this(
        assetProvider = assetProvider,
        prewarmDefaults = prewarmDefaults,
        customClipFactory = clipFactory,
        customStreamLineFactory = null
    )

    private interface AudioPlaybackHandle {
        val isOpen: Boolean
        val isRunning: Boolean
        val isStreaming: Boolean
        val framePosition: Long
        val frameLength: Long
        var microsecondPosition: Long
        val microsecondLength: Long
        val outputLevel: Float get() = 0f
        fun start()
        fun loopContinuously(loopStartMs: Long? = null, loopEndMs: Long? = null)
        fun stop()
        fun close()
        fun applyLinearVolume(volume: Float)
    }

    private class ClipPlaybackHandle(val clip: Clip) : AudioPlaybackHandle {
        override val isOpen: Boolean get() = clip.isOpen
        override val isRunning: Boolean get() = clip.isRunning
        override val isStreaming: Boolean get() = false
        override val framePosition: Long get() = clip.framePosition.toLong()
        override val frameLength: Long get() = clip.frameLength.toLong()
        override var microsecondPosition: Long
            get() = clip.microsecondPosition
            set(value) { clip.microsecondPosition = value }
        override val microsecondLength: Long get() = clip.microsecondLength

        override fun start() {
            clip.start()
        }

        override fun loopContinuously(loopStartMs: Long?, loopEndMs: Long?) {
            applyClipLoopPoints(clip, loopStartMs, loopEndMs)
            clip.loop(Clip.LOOP_CONTINUOUSLY)
        }

        override fun stop() {
            clip.stop()
        }

        override fun close() {
            clip.close()
        }

        override fun applyLinearVolume(volume: Float) {
            if (!clip.isOpen || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return
            val control = clip.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
            val clamped = volume.coerceIn(0f, 1f)
            control.value = if (clamped <= 0.0001f) control.minimum else (20f * log10(clamped)).coerceIn(control.minimum, control.maximum)
        }

        companion object {
            private fun applyClipLoopPoints(clip: Clip, loopStartMs: Long?, loopEndMs: Long?) {
                if (loopStartMs == null && loopEndMs == null) return
                val frameLength = clip.frameLength
                if (frameLength <= 2) return
                val frameRate = clip.format.frameRate.takeIf { it > 0f } ?: 44100f
                val startFrame = (((loopStartMs ?: 0L).coerceAtLeast(0L) * frameRate) / 1000f)
                    .toInt()
                    .coerceIn(0, frameLength - 2)
                val endFrame = loopEndMs?.let {
                    ((it * frameRate) / 1000f).toInt().coerceIn(startFrame + 1, frameLength - 1)
                } ?: -1
                try {
                    clip.setLoopPoints(startFrame, endFrame)
                } catch (_: Exception) {}
            }
        }
    }

    private class StreamingPlaybackHandle(
        private val cue: String,
        private val pcmFormat: AudioFormat,
        private val line: SourceDataLine,
        private val openDecodedStream: () -> AudioInputStream?
    ) : AudioPlaybackHandle {
        private val sampleRate = pcmFormat.sampleRate.takeIf { it > 0f } ?: 44100f
        private val frameSize = pcmFormat.frameSize.takeIf { it > 0 } ?: (pcmFormat.channels.coerceAtLeast(1) * 2)
        private val stateLock = Object()
        private val currentFrame = AtomicLong(0L)
        private val knownTotalFrames = AtomicLong(-1L)
        private val pendingSeekFrame = AtomicLong(-1L)

        @Volatile private var closed = false
        @Volatile private var running = false
        @Volatile private var looping = false
        @Volatile private var loopStartFrame = 0L
        @Volatile private var loopEndFrame = Long.MAX_VALUE
        @Volatile private var softwareLinearGain = 1f
        @Volatile private var pumpThread: Thread? = null

        private val hasHardwareGain: Boolean = runCatching {
            line.isOpen && line.isControlSupported(FloatControl.Type.MASTER_GAIN)
        }.getOrDefault(false)

        private val makeupGain: Float = if (cue.startsWith("music_") || cue.startsWith("gf_")) 1.50f else 1f

        @Volatile var muffleAmount: Float = 0f
        @Volatile private var smoothedRmsLevel: Float = 0f
        override val outputLevel: Float get() = if (running && !closed) smoothedRmsLevel else 0f
        private var currentFilterAlpha: Float = 1f
        private val filterZ1 = FloatArray(2)
        private val filterZ2 = FloatArray(2)

        override val isOpen: Boolean get() = !closed && line.isOpen
        override val isRunning: Boolean get() = !closed && running
        override val isStreaming: Boolean get() = true
        override val framePosition: Long get() = currentFrame.get()
        override val frameLength: Long get() = knownTotalFrames.get().coerceAtLeast(1L)

        override var microsecondPosition: Long
            get() = ((currentFrame.get().toDouble() * 1_000_000.0) / sampleRate.toDouble()).toLong().coerceAtLeast(0L)
            set(value) {
                val targetFrame = ((value.coerceAtLeast(0L).toDouble() * sampleRate.toDouble()) / 1_000_000.0).toLong().coerceAtLeast(0L)
                currentFrame.set(targetFrame)
                pendingSeekFrame.set(targetFrame)
                try {
                    line.flush()
                } catch (_: Exception) {}
                synchronized(stateLock) { stateLock.notifyAll() }
            }

        override val microsecondLength: Long
            get() {
                val total = knownTotalFrames.get()
                return if (total > 0L) ((total.toDouble() * 1_000_000.0) / sampleRate.toDouble()).toLong() else -1L
            }

        override fun start() {
            if (closed) return
            looping = false
            running = true
            ensurePumpStarted()
            synchronized(stateLock) { stateLock.notifyAll() }
        }

        override fun loopContinuously(loopStartMs: Long?, loopEndMs: Long?) {
            if (closed) return
            loopStartFrame = loopStartMs?.let { ((it.coerceAtLeast(0L) * sampleRate) / 1000f).toLong() } ?: 0L
            loopEndFrame = loopEndMs?.let { ((it.coerceAtLeast(1L) * sampleRate) / 1000f).toLong().coerceAtLeast(loopStartFrame + 1L) } ?: Long.MAX_VALUE
            looping = true
            running = true
            ensurePumpStarted()
            synchronized(stateLock) { stateLock.notifyAll() }
        }

        override fun stop() {
            running = false
            try {
                line.stop()
            } catch (_: Exception) {}
            synchronized(stateLock) { stateLock.notifyAll() }
        }

        override fun close() {
            if (closed) return
            closed = true
            running = false
            synchronized(stateLock) { stateLock.notifyAll() }
            pumpThread?.interrupt()
            try {
                line.stop()
                line.flush()
                line.close()
            } catch (_: Exception) {}
        }

        override fun applyLinearVolume(volume: Float) {
            val clamped = volume.coerceIn(0f, 1f)
            softwareLinearGain = clamped
            if (hasHardwareGain && line.isOpen) {
                try {
                    val control = line.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
                    control.value = if (clamped <= 0.0001f) control.minimum else (20f * log10(clamped)).coerceIn(control.minimum, control.maximum)
                } catch (_: Exception) {}
            }
        }

        private fun ensurePumpStarted() {
            synchronized(stateLock) {
                if (pumpThread != null || closed) return
                val thread = Thread(::pumpLoop, "starborn-audio-stream-$cue").apply { isDaemon = true }
                pumpThread = thread
                thread.start()
            }
        }

        private fun skipFrames(stream: AudioInputStream, targetFrames: Long) {
            if (targetFrames <= 0L) return
            var remainingBytes = targetFrames * frameSize.toLong()
            val skipBuf = ByteArray(STREAM_CHUNK_BYTES)
            while (remainingBytes > 0L && !closed) {
                val skipped = stream.skip(remainingBytes)
                if (skipped > 0L) {
                    remainingBytes -= skipped
                } else {
                    val toRead = min(skipBuf.size.toLong(), remainingBytes).toInt()
                    val read = stream.read(skipBuf, 0, toRead)
                    if (read <= 0) break
                    remainingBytes -= read.toLong()
                }
            }
        }

        private fun pumpLoop() {
            val readBuffer = ByteArray(STREAM_CHUNK_BYTES)
            val scaledBuffer = ByteArray(STREAM_CHUNK_BYTES)
            var stream: AudioInputStream? = null
            try {
                while (!closed) {
                    if (!running) {
                        synchronized(stateLock) {
                            if (!running && !closed) {
                                try {
                                    stateLock.wait(100L)
                                } catch (_: InterruptedException) {}
                            }
                        }
                        continue
                    }

                    val seekFrame = pendingSeekFrame.getAndSet(-1L)
                    if (seekFrame >= 0L || stream == null) {
                        try { stream?.close() } catch (_: Exception) {}
                        stream = openDecodedStream()
                        if (stream == null) {
                            running = false
                        smoothedRmsLevel = 0f
                            continue
                        }
                        val target = if (seekFrame >= 0L) seekFrame else currentFrame.get().coerceAtLeast(0L)
                        skipFrames(stream, target)
                        currentFrame.set(target)
                    }

                    val activeStream = stream ?: continue
                    val framesBeforeEnd = if (looping && loopEndFrame < Long.MAX_VALUE) {
                        (loopEndFrame - currentFrame.get()).coerceAtLeast(0L)
                    } else Long.MAX_VALUE

                    if (framesBeforeEnd == 0L) {
                        knownTotalFrames.compareAndSet(-1L, currentFrame.get())
                        try { activeStream.close() } catch (_: Exception) {}
                        stream = null
                        pendingSeekFrame.set(loopStartFrame)
                        continue
                    }

                    val maxBytesToRead = min(
                        readBuffer.size.toLong(),
                        if (framesBeforeEnd == Long.MAX_VALUE) readBuffer.size.toLong() else framesBeforeEnd * frameSize.toLong()
                    ).toInt().coerceAtLeast(frameSize)

                    val bytesRead = activeStream.read(readBuffer, 0, maxBytesToRead)
                    if (bytesRead <= 0) {
                        knownTotalFrames.compareAndSet(-1L, currentFrame.get().coerceAtLeast(1L))
                        try { activeStream.close() } catch (_: Exception) {}
                        stream = null
                        if (looping && !closed) {
                            pendingSeekFrame.set(loopStartFrame)
                        } else {
                            try {
                                line.drain()
                                line.stop()
                            } catch (_: Exception) {}
                            running = false
                        smoothedRmsLevel = 0f
                        }
                        continue
                    }

                    val alignedBytes = bytesRead - (bytesRead % frameSize)
                    if (alignedBytes <= 0) continue

                    val muffle = muffleAmount.coerceIn(0f, 1f)
                    val needSoftwareProcess = !hasHardwareGain || muffle > 0.002f || currentFilterAlpha < 0.996f || makeupGain > 1.001f
                    val outBytes = if (needSoftwareProcess) {
                        val gain = (if (!hasHardwareGain) softwareLinearGain else 1f) * makeupGain * (1f - 0.16f * muffle)
                        val channels = pcmFormat.channels.coerceIn(1, 2)
                        val targetAlpha = if (muffle <= 0.002f) {
                            1f
                        } else {
                            val cutoffHz = 18000f * Math.pow((860.0 / 18000.0), muffle.toDouble()).toFloat()
                            val rc = (2.0 * Math.PI * cutoffHz / sampleRate).toFloat()
                            (rc / (rc + 1f)).coerceIn(0.03f, 1f)
                        }
                        val knee = 0.82f
                        val headroom = 0.16f
                        var i = 0
                        while (i + channels * 2 <= alignedBytes) {
                            currentFilterAlpha += (targetAlpha - currentFilterAlpha) * 0.0035f
                            val a = currentFilterAlpha
                            for (ch in 0 until channels) {
                                val lo = readBuffer[i].toInt() and 0xFF
                                val hi = readBuffer[i + 1].toInt()
                                val sample = ((hi shl 8) or lo).toShort().toFloat()
                                val filtered = if (a >= 0.998f) {
                                    filterZ1[ch] = sample
                                    filterZ2[ch] = sample
                                    sample
                                } else {
                                    val s1 = filterZ1[ch] + a * (sample - filterZ1[ch])
                                    val s2 = filterZ2[ch] + a * (s1 - filterZ2[ch])
                                    filterZ1[ch] = s1
                                    filterZ2[ch] = s2
                                    s2
                                }
                                val norm = (filtered / 32768f) * gain
                                val absNorm = kotlin.math.abs(norm)
                                val limited = if (absNorm <= knee) {
                                    norm
                                } else {
                                    val shaped = knee + headroom * kotlin.math.tanh(((absNorm - knee) / headroom).toDouble()).toFloat()
                                    if (norm >= 0f) shaped else -shaped
                                }
                                val scaled = (limited * 32767f).toInt().coerceIn(-32768, 32767)
                                scaledBuffer[i] = (scaled and 0xFF).toByte()
                                scaledBuffer[i + 1] = ((scaled ushr 8) and 0xFF).toByte()
                                i += 2
                            }
                        }
                        while (i < alignedBytes) {
                            scaledBuffer[i] = readBuffer[i]
                            i++
                        }
                        scaledBuffer
                    } else {
                        readBuffer
                    }

                    if (!closed && running) {
                        var sumSq = 0.0
                        var sampleCount = 0
                        var sIdx = 0
                        while (sIdx + 1 < alignedBytes) {
                            val lo = outBytes[sIdx].toInt() and 0xFF
                            val hi = outBytes[sIdx + 1].toInt()
                            val v = ((hi shl 8) or lo).toShort().toFloat() / 32768f
                            sumSq += (v * v).toDouble()
                            sampleCount++
                            sIdx += 4
                        }
                        if (sampleCount > 0) {
                            val rms = (kotlin.math.sqrt(sumSq / sampleCount) * 2.35).toFloat().coerceIn(0f, 1f)
                            val prev = smoothedRmsLevel
                            smoothedRmsLevel = if (rms >= prev) prev + (rms - prev) * 0.55f else prev + (rms - prev) * 0.25f
                        }
                        if (!line.isRunning) {
                            line.start()
                        }
                        val written = line.write(outBytes, 0, alignedBytes)
                        if (written > 0) {
                            currentFrame.addAndGet((written / frameSize).toLong())
                        }
                    }
                }
            } catch (_: InterruptedException) {
                // Normal shutdown
            } catch (_: Exception) {
                running = false
            } finally {
                try { stream?.close() } catch (_: Exception) {}
            }
        }
    }

    private data class Playing(
        val handle: AudioPlaybackHandle,
        var cueGain: Float,
        var managedBed: Boolean = false,
        var gainVersion: Int = 0,
        val loop: Boolean,
        val loopStartMs: Long? = null,
        val loopEndMs: Long? = null,
        var envelope: Float = 1f,
        var fadeVersion: Long = 0,
        var outgoingMusicGain: Float? = null
    )

    private data class CachedPcm(val format: AudioFormat, val bytes: ByteArray)

    private val useStreamingTracks: Boolean = customStreamLineFactory != null || customClipFactory == null
    private val effectiveClipFactory: (AudioFormat) -> Clip = customClipFactory ?: { format ->
        AudioSystem.getLine(DataLine.Info(Clip::class.java, format)) as Clip
    }
    private val effectiveStreamLineFactory: (AudioFormat) -> SourceDataLine = customStreamLineFactory ?: { format ->
        AudioSystem.getLine(DataLine.Info(SourceDataLine::class.java, format)) as SourceDataLine
    }

    private val musicWorker: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { task ->
        Thread(task, "starborn-music-worker").apply { isDaemon = true }
    }
    private val sfxWorker: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { task ->
        Thread(task, "starborn-sfx-worker").apply { isDaemon = true }
    }
    private val audioLoader: ExecutorService = Executors.newFixedThreadPool(3) { task ->
        Thread(task, "starborn-audio-loader").apply { isDaemon = true }
    }

    private val active = ConcurrentHashMap<Pair<AudioCueType, String>, Playing>()
    private val polyphonicSfx = ConcurrentHashMap<Pair<AudioCueType, String>, CopyOnWriteArrayList<Playing>>()
    private val fadingOutHandles = ConcurrentHashMap.newKeySet<AudioPlaybackHandle>()
    private val sfxPcmCache = ConcurrentHashMap<String, CachedPcm>()
    private val userGains = ConcurrentHashMap<AudioCueType, Float>()
    private val layerGains = ConcurrentHashMap<AudioCueType, Float>()
    private val layerVersions = ConcurrentHashMap<AudioCueType, Long>()
    private val reported = ConcurrentHashMap.newKeySet<String>()
    private val musicGeneration = AtomicLong(0)
    private val ambientGeneration = AtomicLong(0)
    private var pendingMusicCue: String? = null
    private var musicBaseGain = 1f
    // Streams load concurrently. Only an explicit stop may retire a sibling in a managed room.
    private val pendingBeds = ConcurrentHashMap<String, Long>()
    private val pendingLevels = mutableMapOf<String, Float>()
    private val musicPositions = mutableMapOf<String, Long>()
    private val overlayPausedMusicCues = ConcurrentHashMap.newKeySet<String>()
    @Volatile private var lastEndedMusicCue: String? = null
    @Volatile private var lastEndedMusicDurationMs: Long? = null
    private var backgroundPaused = false

    @Volatile private var masterGain: Float = 1f
    @Volatile private var isMuted: Boolean = false
    @Volatile private var released = false
    @Volatile private var transientMusicDuckMultiplier: Float = 1f
    @Volatile private var currentMuffleAmount: Float = 0f
    @Volatile private var targetMuffleAmount: Float = 0f
    private val dips = mapOf(AudioCueType.MUSIC to DuckEnvelope(), AudioCueType.AMBIENT to DuckEnvelope())
    @Volatile private var ambientDipGain = 1f
    private val muffleVersion = AtomicLong(0)

    init {
        val cleanupTask = Runnable {
            active.entries.toList().forEach { (key, playing) ->
                if (!playing.loop && !playing.handle.isRunning && playing.handle.framePosition >= playing.handle.frameLength) {
                    if (key.first == AudioCueType.MUSIC && key.second !in overlayPausedMusicCues && !backgroundPaused) {
                        lastEndedMusicCue = key.second
                        lastEndedMusicDurationMs = playing.handle.microsecondLength.takeIf { it > 0L }?.div(1_000L)
                            ?: (playing.handle.microsecondPosition / 1_000L).takeIf { it > 0L }
                    }
                    if (active.remove(key, playing)) {
                        try {
                            playing.handle.close()
                        } catch (_: Exception) {}
                    }
                }
            }
            polyphonicSfx.entries.toList().forEach { (key, voices) ->
                voices.toList().forEach { playing ->
                    if (!playing.loop && !playing.handle.isRunning && playing.handle.framePosition >= playing.handle.frameLength) {
                        if (voices.remove(playing)) {
                            try {
                                playing.handle.close()
                            } catch (_: Exception) {}
                        }
                    }
                }
                if (voices.isEmpty()) {
                    polyphonicSfx.remove(key, voices)
                }
            }
        }
        sfxWorker.scheduleAtFixedRate(cleanupTask, 1, 1, TimeUnit.SECONDS)
        musicWorker.scheduleAtFixedRate(cleanupTask, 1, 1, TimeUnit.SECONDS)

        if (prewarmDefaults) {
            prewarm(DEFAULT_PREWARM_CUES)
        }
    }

    private fun workerFor(type: AudioCueType): ScheduledExecutorService =
        if (type == AudioCueType.MUSIC || type == AudioCueType.AMBIENT) musicWorker else sfxWorker

    fun setMasterGain(gain: Float) {
        masterGain = gain.coerceIn(0f, 1f)
        updateAllGains()
    }

    fun setMuted(muted: Boolean) {
        if (isMuted != muted) {
            isMuted = muted
            updateAllGains()
        }
    }

    private fun updateAllGains() {
        active.forEach { (key, playing) -> applyGain(key.first, playing) }
        polyphonicSfx.forEach { (key, voices) -> voices.forEach { applyGain(key.first, it) } }
    }

    @Volatile internal var onHaptic: ((String) -> Unit)? = null

    @Volatile internal var onPulse: ((SoundPulse) -> Unit)? = null

    override fun execute(command: AudioCommand) {
        if (!released && command is AudioCommand.Play) command.pulse?.let { onPulse?.invoke(it) }
        if (!released && command is AudioCommand.Play && command.triggerHaptic) {
            onHaptic?.invoke(command.cueId)
        }
        val worker = when (command) {
            is AudioCommand.Play -> workerFor(command.type)
            is AudioCommand.Stop -> workerFor(command.type)
            is AudioCommand.Duck -> workerFor(command.type)
            is AudioCommand.Restore -> workerFor(command.type)
            is AudioCommand.TransientDuck -> workerFor(command.type)
            is AudioCommand.SetMuffle -> workerFor(command.type)
        }
        enqueue(worker) {
            when (command) {
                is AudioCommand.Play -> play(command)
                is AudioCommand.Stop -> stopCue(command)
                is AudioCommand.Duck -> {
                    val target = if (command.absoluteLevel && musicBaseGain > 0f)
                        command.gain / musicBaseGain else command.gain
                    fadeLayer(command.type, target, command.fadeMs)
                }
                is AudioCommand.Restore -> fadeLayer(command.type, 1f, command.fadeMs)
                is AudioCommand.TransientDuck -> triggerTransientDuck(command)
                is AudioCommand.SetMuffle -> scheduleMuffle(command.amount, command.fadeMs)
            }
        }
    }

    private fun triggerTransientDuck(command: AudioCommand.TransientDuck) {
        val type = command.type
        val envelope = dips[type] ?: return
        val running = envelope.active
        envelope.add(System.nanoTime() / 1_000_000L, command)
        if (running) return
        fun tick() {
            if (released) return
            val level = envelope.gain(System.nanoTime() / 1_000_000L)
            if (type == AudioCueType.MUSIC) transientMusicDuckMultiplier = level else ambientDipGain = level
            active.forEach { (key, playing) -> if (key.first == type) applyGain(type, playing) }
            if (envelope.active && !musicWorker.isShutdown) musicWorker.schedule({ tick() }, 12, TimeUnit.MILLISECONDS)
        }
        tick()
    }

    private fun scheduleMuffle(targetAmount: Float, fadeMs: Long) {
        val clamped = targetAmount.coerceIn(0f, 1f)
        if (kotlin.math.abs(clamped - targetMuffleAmount) < 0.005f && kotlin.math.abs(clamped - currentMuffleAmount) > 0.005f) {
            return
        }
        val ver = muffleVersion.incrementAndGet()
        targetMuffleAmount = clamped
        val start = currentMuffleAmount
        if (fadeMs <= 0L || kotlin.math.abs(clamped - start) < 0.005f) {
            currentMuffleAmount = clamped
            applyMuffleToActiveStreams(clamped)
            return
        }
        val mufflingIn = clamped > start
        val clampedFadeMs = fadeMs.coerceIn(20L, 5000L)
        val steps = (clampedFadeMs / 16L).toInt().coerceAtLeast(1)
        for (step in 1..steps) {
            try {
                musicWorker.schedule({
                    if (!released && muffleVersion.get() == ver) {
                        val frac = step.toFloat() / steps.toFloat()
                        val eased = if (mufflingIn) {
                            val inv = 1f - frac
                            1f - inv * inv * inv
                        } else {
                            kotlin.math.sin(frac.toDouble() * Math.PI / 2.0).toFloat()
                        }
                        val v = if (step == steps) clamped else (start + (clamped - start) * eased).coerceIn(0f, 1f)
                        currentMuffleAmount = v
                        applyMuffleToActiveStreams(v)
                    }
                }, clampedFadeMs * step / steps, TimeUnit.MILLISECONDS)
            } catch (_: java.util.concurrent.RejectedExecutionException) {}
        }
    }

    private fun applyMuffleToActiveStreams(amount: Float) {
        active.forEach { (key, playing) ->
            if (key.first == AudioCueType.MUSIC) {
                (playing.handle as? StreamingPlaybackHandle)?.muffleAmount = amount
            }
        }
        fadingOutHandles.forEach { handle ->
            (handle as? StreamingPlaybackHandle)?.muffleAmount = amount
        }
    }

    private fun stopCue(command: AudioCommand.Stop) {
        val key = command.type to normalize(command.cueId)
        if (command.type == AudioCueType.MUSIC && pendingMusicCue == key.second) {
            musicGeneration.incrementAndGet()
            pendingMusicCue = null
        }
        if (command.type == AudioCueType.MUSIC && lastEndedMusicCue == key.second) {
            lastEndedMusicCue = null
            lastEndedMusicDurationMs = null
        }
        if (command.type == AudioCueType.AMBIENT) {
            pendingBeds.remove(key.second)
            pendingLevels.remove(key.second)
        }
        polyphonicSfx.remove(key)?.forEach { voice ->
            if (command.fadeMs > 0) {
                fadingOutHandles.add(voice.handle)
                fade(command.type, voice, 0f, command.fadeMs) {
                    fadingOutHandles.remove(voice.handle)
                    try {
                        voice.handle.stop()
                        voice.handle.close()
                    } catch (_: Exception) {}
                }
            } else {
                try {
                    voice.handle.stop()
                    voice.handle.close()
                } catch (_: Exception) {}
            }
        }
        val playing = active.remove(key) ?: return
        if (command.type == AudioCueType.MUSIC) {
            overlayPausedMusicCues.remove(key.second)
            musicPositions[key.second] = playing.handle.microsecondPosition
            playing.outgoingMusicGain = layerGains[AudioCueType.MUSIC] ?: 1f
            refreshAmbientCoexistenceGains()
        }
        if (command.fadeMs > 0) {
            fadingOutHandles.add(playing.handle)
            fade(command.type, playing, 0f, command.fadeMs) {
                fadingOutHandles.remove(playing.handle)
                try {
                    playing.handle.stop()
                    playing.handle.close()
                } catch (_: Exception) {}
            }
        } else {
            try {
                playing.handle.stop()
                playing.handle.close()
            } catch (_: Exception) {}
        }
    }

    override fun resetMusicPlayback() {
        enqueue(musicWorker) {
            musicGeneration.incrementAndGet()
            pendingMusicCue = null
            lastEndedMusicCue = null
            lastEndedMusicDurationMs = null
            overlayPausedMusicCues.clear()
            active.entries.filter { it.key.first == AudioCueType.MUSIC }.forEach { (key, playing) ->
                if (active.remove(key, playing)) {
                    playing.handle.stop()
                    playing.handle.close()
                }
            }
            musicPositions.clear()
            refreshAmbientCoexistenceGains()
        }
    }

    fun hasCue(cueId: String): Boolean {
        val normalized = normalize(cueId)
        return normalized.isNotEmpty() && resolvePath(normalized) != null
    }

    fun currentMusicPositionMs(expectedCueId: String? = null): Long? {
        val playing = if (expectedCueId != null) {
            val normalized = normalize(expectedCueId)
            if (normalized.isEmpty()) return null
            active[AudioCueType.MUSIC to normalized]
        } else {
            active.entries.firstOrNull { it.key.first == AudioCueType.MUSIC }?.value
        } ?: return null
        return try {
            if (!playing.handle.isOpen) {
                null
            } else {
                val lenUs = playing.handle.microsecondLength
                val posUs = playing.handle.microsecondPosition
                val wrappedUs = if (lenUs > 0L) Math.floorMod(posUs, lenUs) else posUs.coerceAtLeast(0L)
                wrappedUs / 1_000L
            }
        } catch (_: Exception) {
            null
        }
    }

    fun restartCurrentMusicFromStart(expectedCueId: String? = null) {
        enqueue(musicWorker) {
            val targetEntry = if (expectedCueId != null) {
                val normalized = normalize(expectedCueId)
                if (normalized.isEmpty()) return@enqueue
                active.entries.firstOrNull { it.key == (AudioCueType.MUSIC to normalized) }
            } else {
                active.entries.firstOrNull { it.key.first == AudioCueType.MUSIC }
            } ?: return@enqueue
            val cueKey = targetEntry.key.second
            val playing = targetEntry.value
            musicPositions.remove(cueKey)
            try {
                if (playing.handle.isOpen) {
                    playing.handle.microsecondPosition = 0L
                    if (!backgroundPaused && !overlayPausedMusicCues.contains(cueKey) && !playing.handle.isRunning) {
                        if (playing.loop) playing.handle.loopContinuously(playing.loopStartMs, playing.loopEndMs) else playing.handle.start()
                    }
                }
            } catch (_: Exception) {}
        }
    }

    override fun setMusicPaused(paused: Boolean, expectedCueId: String?) {
        setMusicPausedForOverlay(paused, expectedCueId)
    }

    override fun seekMusicTo(positionMs: Long, expectedCueId: String?) {
        enqueue(musicWorker) {
            val targetEntry = if (expectedCueId != null) {
                val normalized = normalize(expectedCueId)
                if (normalized.isEmpty()) return@enqueue
                active.entries.firstOrNull { it.key == (AudioCueType.MUSIC to normalized) }
            } else {
                active.entries.firstOrNull { it.key.first == AudioCueType.MUSIC }
            } ?: return@enqueue
            val cueKey = targetEntry.key.second
            val playing = targetEntry.value
            try {
                if (playing.handle.isOpen) {
                    val lenUs = playing.handle.microsecondLength
                    val requestedUs = positionMs.coerceAtLeast(0L) * 1_000L
                    val clampedUs = if (lenUs > 0L) {
                        requestedUs.coerceIn(0L, (lenUs - 200_000L).coerceAtLeast(0L))
                    } else requestedUs
                    if (lastEndedMusicCue == cueKey) {
                        lastEndedMusicCue = null
                        lastEndedMusicDurationMs = null
                    }
                    musicPositions[cueKey] = clampedUs
                    playing.handle.microsecondPosition = clampedUs
                    if (!backgroundPaused && !overlayPausedMusicCues.contains(cueKey) && !playing.handle.isRunning) {
                        if (playing.loop) playing.handle.loopContinuously(playing.loopStartMs, playing.loopEndMs) else playing.handle.start()
                    }
                }
            } catch (_: Exception) {}
        }
    }

    override fun musicTransportSnapshot(expectedCueId: String?): MusicTransportSnapshot? {
        val normalizedExpected = expectedCueId?.let(::normalize)?.takeIf { it.isNotEmpty() }
        val targetEntry = if (normalizedExpected != null) {
            active.entries.firstOrNull { it.key == (AudioCueType.MUSIC to normalizedExpected) }
        } else {
            active.entries.firstOrNull { it.key.first == AudioCueType.MUSIC }
        }
        if (targetEntry != null) {
            val cueKey = targetEntry.key.second
            val playing = targetEntry.value
            return try {
                if (!playing.handle.isOpen) {
                    null
                } else {
                    val lenUs = playing.handle.microsecondLength
                    val posUs = playing.handle.microsecondPosition.coerceAtLeast(0L)
                    val durationMs = if (lenUs > 0L) lenUs / 1_000L else null
                    val positionMs = if (playing.loop && lenUs > 0L) Math.floorMod(posUs, lenUs) / 1_000L else posUs / 1_000L
                    val paused = cueKey in overlayPausedMusicCues || backgroundPaused
                    val ended = !playing.loop && !paused && !playing.handle.isRunning &&
                        playing.handle.framePosition >= playing.handle.frameLength
                    if (ended) {
                        lastEndedMusicCue = cueKey
                        lastEndedMusicDurationMs = durationMs ?: positionMs.takeIf { it > 0L }
                    }
                    MusicTransportSnapshot(
                        cueId = cueKey,
                        positionMs = if (ended && durationMs != null) durationMs else positionMs,
                        durationMs = durationMs,
                        isPlaying = !ended && !paused && playing.handle.isRunning,
                        isPaused = paused,
                        isEnded = ended,
                        outputLevel = if (ended || paused || !playing.handle.isRunning) 0f else playing.handle.outputLevel.coerceIn(0f, 1f)
                    )
                }
            } catch (_: Exception) {
                null
            }
        }
        val pending = pendingMusicCue
        if (pending != null && (normalizedExpected == null || pending == normalizedExpected)) {
            return MusicTransportSnapshot(
                cueId = pending,
                positionMs = 0L,
                durationMs = null,
                isPlaying = true,
                isPaused = false,
                isEnded = false
            )
        }
        val endedCue = lastEndedMusicCue
        if (endedCue != null && (normalizedExpected == null || endedCue == normalizedExpected)) {
            val dur = lastEndedMusicDurationMs
            return MusicTransportSnapshot(
                cueId = endedCue,
                positionMs = dur ?: 0L,
                durationMs = dur,
                isPlaying = false,
                isPaused = false,
                isEnded = true
            )
        }
        return null
    }

    fun setMusicPausedForOverlay(paused: Boolean, expectedCueId: String? = null) {
        enqueue(musicWorker) {
            val targetEntry = if (expectedCueId != null) {
                val normalized = normalize(expectedCueId)
                if (normalized.isEmpty()) return@enqueue
                active.entries.firstOrNull { it.key == (AudioCueType.MUSIC to normalized) }
            } else {
                active.entries.firstOrNull { it.key.first == AudioCueType.MUSIC }
            }
            val cueKey = targetEntry?.key?.second ?: expectedCueId?.let(::normalize)?.takeIf { it.isNotEmpty() } ?: return@enqueue
            if (paused) overlayPausedMusicCues.add(cueKey) else overlayPausedMusicCues.remove(cueKey)
            val playing = targetEntry?.value ?: return@enqueue
            try {
                if (paused) {
                    playing.handle.stop()
                } else if (!backgroundPaused && playing.handle.isOpen && !playing.handle.isRunning) {
                    if (playing.loop) playing.handle.loopContinuously(playing.loopStartMs, playing.loopEndMs) else playing.handle.start()
                }
            } catch (_: Exception) {}
        }
    }

    fun setBackgroundPaused(paused: Boolean) {
        enqueue(musicWorker) {
            if (backgroundPaused == paused) return@enqueue
            backgroundPaused = paused
            active.entries.filter { it.key.first == AudioCueType.MUSIC }.forEach { (key, playing) ->
                if (paused) {
                    playing.handle.stop()
                } else if (!overlayPausedMusicCues.contains(key.second)) {
                    if (playing.loop) playing.handle.loopContinuously(playing.loopStartMs, playing.loopEndMs) else playing.handle.start()
                }
            }
        }
    }

    override fun setUserGain(type: AudioCueType, gain: Float) {
        enqueue(workerFor(type)) {
            userGains[type] = gain.coerceIn(0f, 1f)
            active.forEach { (key, playing) -> if (key.first == type) applyGain(type, playing) }
            polyphonicSfx.forEach { (key, voices) -> if (key.first == type) voices.forEach { applyGain(type, it) } }
        }
    }

    private fun enqueue(worker: ScheduledExecutorService, action: () -> Unit) {
        if (released) return
        try {
            worker.execute { if (!released) action() }
        } catch (_: java.util.concurrent.RejectedExecutionException) {}
    }

    private fun normalize(cue: String) = cue.trim().lowercase().replace('-', '_')

    fun prewarm(cues: Collection<String>) {
        enqueue(sfxWorker) {
            cues.forEach { rawCue ->
                val cue = normalize(rawCue)
                if (cue.isNotEmpty() && !sfxPcmCache.containsKey(cue) && !released) {
                    try {
                        loadPcm(cue)?.let { pcm ->
                            sfxPcmCache[cue] = pcm
                        }
                    } catch (_: Exception) {}
                }
            }
        }
    }

    private fun resolvePath(cue: String): String? {
        val candidates = listOf(
            "raw/$cue.mp3", "raw/$cue.wav", "raw/$cue.ogg",
            "$cue.mp3", "$cue.wav",
            "audio/$cue.wav", "audio/$cue.mp3", "audio/$cue.ogg"
        )
        return candidates.firstOrNull(assetProvider::exists)
    }

    private fun createPcmFormat(format: AudioFormat): AudioFormat {
        val sampleRate = if (format.sampleRate > 0) format.sampleRate else 44100f
        val channels = if (format.channels > 0) format.channels else 2
        return AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED,
            sampleRate, 16,
            channels, channels * 2,
            sampleRate, false
        )
    }

    private fun loadPcm(cue: String): CachedPcm? {
        val path = resolvePath(cue) ?: return null
        return assetProvider.open(path)?.use { raw ->
            AudioSystem.getAudioInputStream(BufferedInputStream(raw)).use { encoded ->
                val format = encoded.format
                val pcmFormat = createPcmFormat(format)
                if (format.encoding == AudioFormat.Encoding.PCM_SIGNED) {
                    val bytes = encoded.readAllBytes()
                    if (bytes.size <= 2_500_000) CachedPcm(format, bytes) else null
                } else {
                    AudioSystem.getAudioInputStream(pcmFormat, encoded).use { decoded ->
                        val bytes = decoded.readAllBytes()
                        if (bytes.size <= 2_500_000) CachedPcm(pcmFormat, bytes) else null
                    }
                }
            }
        }
    }

    private fun openTrackHandle(cue: String, path: String): AudioPlaybackHandle? {
        if (useStreamingTracks) {
            val probeFormat = assetProvider.open(path)?.use { raw ->
                AudioSystem.getAudioInputStream(BufferedInputStream(raw)).use { encoded ->
                    createPcmFormat(encoded.format)
                }
            } ?: return null

            val line = effectiveStreamLineFactory(probeFormat)
            line.open(probeFormat, STREAM_LINE_BUFFER_BYTES)
            val streamOpener: () -> AudioInputStream? = {
                val raw = assetProvider.open(path)
                if (raw == null) null else {
                    try {
                        val encoded = AudioSystem.getAudioInputStream(BufferedInputStream(raw))
                        if (encoded.format.encoding == AudioFormat.Encoding.PCM_SIGNED &&
                            encoded.format.sampleSizeInBits == 16 &&
                            !encoded.format.isBigEndian
                        ) {
                            encoded
                        } else {
                            AudioSystem.getAudioInputStream(probeFormat, encoded)
                        }
                    } catch (e: Exception) {
                        try { raw.close() } catch (_: Exception) {}
                        null
                    }
                }
            }
            return StreamingPlaybackHandle(cue, probeFormat, line, streamOpener)
        } else {
            var loadedClip: Clip? = null
            try {
                assetProvider.open(path)?.use { raw ->
                    AudioSystem.getAudioInputStream(BufferedInputStream(raw)).use { encoded ->
                        val format = encoded.format
                        val pcmFormat = createPcmFormat(format)
                        val clip = effectiveClipFactory(if (format.encoding == AudioFormat.Encoding.PCM_SIGNED) format else pcmFormat)
                        loadedClip = clip
                        if (format.encoding == AudioFormat.Encoding.PCM_SIGNED) {
                            clip.open(encoded)
                        } else {
                            AudioSystem.getAudioInputStream(pcmFormat, encoded).use { decoded ->
                                clip.open(decoded)
                            }
                        }
                    }
                }
                return loadedClip?.let(::ClipPlaybackHandle)
            } catch (e: Exception) {
                try { loadedClip?.close() } catch (_: Exception) {}
                throw e
            }
        }
    }

    private fun play(command: AudioCommand.Play) {
        val cue = normalize(command.cueId)
        if (cue.isEmpty()) return
        val key = command.type to cue
        val existing = active[key]
        if (command.retarget && command.type == AudioCueType.AMBIENT) {
            if (existing != null) {
                val version = ++existing.gainVersion
                val start = existing.cueGain
                existing.managedBed = command.managedBed
                for (step in 1..18) musicWorker.schedule({
                    if (!released && active[key] === existing && existing.gainVersion == version) {
                        existing.cueGain = start + (command.gain - start) * step / 18f
                        applyGain(command.type, existing)
                    }
                }, step * 25L, TimeUnit.MILLISECONDS)
                return
            }
            if (cue in pendingBeds.keys) {
                pendingLevels[cue] = command.gain
                return
            }
        }
        if (!command.restartFromBeginning && command.loop && existing?.loop == true && existing.handle.isRunning) return

        when (command.type) {
            AudioCueType.MUSIC -> playMusicCrossfaded(command, key, cue)
            AudioCueType.AMBIENT -> playAmbientCrossfaded(command, key, cue)
            else -> playSfxOrVoice(command, key, cue)
        }
    }

    private fun playAmbientCrossfaded(command: AudioCommand.Play, key: Pair<AudioCueType, String>, cue: String) {
        if (!command.restartFromBeginning && command.loop && cue in pendingBeds.keys) return
        val currentGen = ambientGeneration.incrementAndGet()
        if (!command.managedBed) {
            pendingBeds.clear()
            pendingLevels.clear()
        }
        pendingBeds[cue] = currentGen

        val outgoing = active.entries.filter { !command.managedBed && it.key.first == AudioCueType.AMBIENT && it.key != key }
        outgoing.forEach { (oldKey, oldPlaying) ->
            if (active.remove(oldKey, oldPlaying)) {
                val fadeOutMs = if (command.fadeMs > 0) command.fadeMs else 280L
                fadingOutHandles.add(oldPlaying.handle)
                fade(AudioCueType.AMBIENT, oldPlaying, 0f, fadeOutMs) {
                    fadingOutHandles.remove(oldPlaying.handle)
                    try {
                        oldPlaying.handle.stop()
                        oldPlaying.handle.close()
                    } catch (_: Exception) {}
                }
            }
        }

        active.remove(key)?.let { oldSame ->
            try {
                oldSame.handle.stop()
                oldSame.handle.close()
            } catch (_: Exception) {}
        }

        if (released) return
        try {
            audioLoader.execute {
                if (released || pendingBeds[cue] != currentGen) return@execute
                var handle: AudioPlaybackHandle? = null
                try {
                    val path = resolvePath(cue) ?: return@execute
                    handle = openTrackHandle(cue, path)
                    if (released || pendingBeds[cue] != currentGen) {
                        try { handle?.close() } catch (_: Exception) {}
                        return@execute
                    }
                    val readyHandle = handle ?: return@execute
                    try {
                        musicWorker.execute {
                            if (released || pendingBeds[cue] != currentGen) {
                                try { readyHandle.close() } catch (_: Exception) {}
                                return@execute
                            }
                            pendingBeds.remove(cue, currentGen)
                            val startEnvelope = if (command.fadeMs > 0) 0f else 1f
                            val playing = Playing(
                                handle = readyHandle,
                                cueGain = pendingLevels.remove(cue) ?: command.gain,
                                managedBed = command.managedBed,
                                loop = command.loop,
                                loopStartMs = command.loopStartMs,
                                loopEndMs = command.loopEndMs,
                                envelope = startEnvelope
                            )
                            active[key] = playing
                            applyGain(AudioCueType.AMBIENT, playing)
                            if (command.loop) {
                                readyHandle.loopContinuously(command.loopStartMs, command.loopEndMs)
                            } else {
                                readyHandle.start()
                            }
                            if (command.fadeMs > 0) {
                                fade(AudioCueType.AMBIENT, playing, 1f, command.fadeMs)
                            }
                        }
                    } catch (_: java.util.concurrent.RejectedExecutionException) {
                        try { readyHandle.close() } catch (_: Exception) {}
                    }
                } catch (error: Exception) {
                    try { handle?.close() } catch (_: Exception) {}
                    if (reported.add(cue)) System.err.println("Starborn audio '$cue': ${error.message}")
                } finally {
                    enqueue(musicWorker) {
                        if (pendingBeds.remove(cue, currentGen)) pendingLevels.remove(cue)
                    }
                }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {}
    }

    private fun playMusicCrossfaded(command: AudioCommand.Play, key: Pair<AudioCueType, String>, cue: String) {
        if (!command.restartFromBeginning && command.loop && pendingMusicCue == cue) return
        val currentGen = musicGeneration.incrementAndGet()
        pendingMusicCue = cue
        lastEndedMusicCue = null
        lastEndedMusicDurationMs = null
        overlayPausedMusicCues.remove(cue)

        val outgoing = active.entries.filter { it.key.first == AudioCueType.MUSIC && it.key != key }
        outgoing.forEach { (oldKey, oldPlaying) ->
            if (active.remove(oldKey, oldPlaying)) {
                oldPlaying.outgoingMusicGain = layerGains[AudioCueType.MUSIC] ?: 1f
                musicPositions[oldKey.second] = oldPlaying.handle.microsecondPosition
                val fadeOutMs = if (command.fadeMs > 0) command.fadeMs else 400L
                fadingOutHandles.add(oldPlaying.handle)
                fade(AudioCueType.MUSIC, oldPlaying, 0f, fadeOutMs) {
                    fadingOutHandles.remove(oldPlaying.handle)
                    try {
                        oldPlaying.handle.stop()
                        oldPlaying.handle.close()
                    } catch (_: Exception) {}
                }
            }
        }

        active.remove(key)?.let { oldSame ->
            musicPositions[cue] = oldSame.handle.microsecondPosition
            try {
                oldSame.handle.stop()
                oldSame.handle.close()
            } catch (_: Exception) {}
        }

        // The outgoing track keeps its mix through the crossfade. The next cue
        // starts at its own level, and can receive its own layer changes.
        layerVersions[AudioCueType.MUSIC] = (layerVersions[AudioCueType.MUSIC] ?: 0) + 1
        layerGains[AudioCueType.MUSIC] = 1f
        musicBaseGain = command.gain
        if (released) return
        try {
            audioLoader.execute {
                if (released || musicGeneration.get() != currentGen) return@execute
                var handle: AudioPlaybackHandle? = null
                try {
                    val path = resolvePath(cue) ?: return@execute
                    handle = openTrackHandle(cue, path)
                    if (released || musicGeneration.get() != currentGen) {
                        try { handle?.close() } catch (_: Exception) {}
                        return@execute
                    }
                    val readyHandle = handle ?: return@execute
                    try {
                        musicWorker.execute {
                            if (released || musicGeneration.get() != currentGen) {
                                try { readyHandle.close() } catch (_: Exception) {}
                                return@execute
                            }
                            pendingMusicCue = null

                            active.entries.filter { it.key.first == AudioCueType.MUSIC && it.key != key }.forEach { (oldKey, oldPlaying) ->
                                if (active.remove(oldKey, oldPlaying)) {
                                    oldPlaying.outgoingMusicGain = layerGains[AudioCueType.MUSIC] ?: 1f
                                    val fadeOutMs = if (command.fadeMs > 0) command.fadeMs else 400L
                                    fadingOutHandles.add(oldPlaying.handle)
                                    fade(AudioCueType.MUSIC, oldPlaying, 0f, fadeOutMs) {
                                        fadingOutHandles.remove(oldPlaying.handle)
                                        try {
                                            oldPlaying.handle.stop()
                                            oldPlaying.handle.close()
                                        } catch (_: Exception) {}
                                    }
                                }
                            }

                            val startEnvelope = if (command.fadeMs > 0) 0f else 1f
                            val playing = Playing(
                                handle = readyHandle,
                                cueGain = command.gain,
                                loop = command.loop,
                                loopStartMs = command.loopStartMs,
                                loopEndMs = command.loopEndMs,
                                envelope = startEnvelope
                            )
                            active[key] = playing
                            applyGain(AudioCueType.MUSIC, playing)
                            if (command.restartFromBeginning) musicPositions.remove(cue)
                            readyHandle.microsecondPosition = if (command.loop && !command.restartFromBeginning)
                                musicPositions[cue] ?: 0L else 0L
                            if (!backgroundPaused) {
                                if (command.loop) {
                                    readyHandle.loopContinuously(command.loopStartMs, command.loopEndMs)
                                } else {
                                    readyHandle.start()
                                }
                            }
                            if (command.fadeMs > 0) {
                                fade(AudioCueType.MUSIC, playing, 1f, command.fadeMs)
                            }
                            (readyHandle as? StreamingPlaybackHandle)?.muffleAmount = currentMuffleAmount
                            refreshAmbientCoexistenceGains()
                        }
                    } catch (_: java.util.concurrent.RejectedExecutionException) {
                        try { readyHandle.close() } catch (_: Exception) {}
                    }
                } catch (error: Exception) {
                    try { handle?.close() } catch (_: Exception) {}
                    if (reported.add(cue)) System.err.println("Starborn audio '$cue': ${error.message}")
                } finally {
                    enqueue(musicWorker) {
                        if (musicGeneration.get() == currentGen) pendingMusicCue = null
                    }
                }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {}
    }

    private fun playSfxOrVoice(command: AudioCommand.Play, key: Pair<AudioCueType, String>, cue: String) {
        val isSfx = command.type == AudioCueType.UI || command.type == AudioCueType.BATTLE || command.type == AudioCueType.VOICE
        val allowPolyphony = !command.loop && (command.type == AudioCueType.UI || command.type == AudioCueType.BATTLE)
        var clip: Clip? = null
        try {
            if (command.type == AudioCueType.VOICE) {
                active.entries.filter { it.key.first == AudioCueType.VOICE }.forEach { (oldKey, old) ->
                    active.remove(oldKey, old)
                    try {
                        old.handle.stop()
                        old.handle.close()
                    } catch (_: Exception) {}
                }
            }
            if (!allowPolyphony) {
                active.remove(key)?.let {
                    try {
                        it.handle.stop()
                        it.handle.close()
                    } catch (_: Exception) {}
                }
            }

            val cached = if (isSfx) sfxPcmCache[cue] else null
            if (cached != null) {
                val (openFmt, pcmBytes) = transformSfxPcm(cached, command.pitch, command.pan)
                val newClip = effectiveClipFactory(openFmt)
                clip = newClip
                newClip.open(openFmt, pcmBytes, 0, pcmBytes.size)
            } else {
                val path = resolvePath(cue) ?: return
                assetProvider.open(path)?.use { raw ->
                    AudioSystem.getAudioInputStream(BufferedInputStream(raw)).use { encoded ->
                        val format = encoded.format
                        val pcmFormat = createPcmFormat(format)
                        if (format.encoding == AudioFormat.Encoding.PCM_SIGNED) {
                            if (isSfx) {
                                val bytes = encoded.readAllBytes()
                                val baseCached = CachedPcm(format, bytes)
                                if (bytes.size <= 2_500_000) sfxPcmCache[cue] = baseCached
                                val (openFmt, pcmBytes) = transformSfxPcm(baseCached, command.pitch, command.pan)
                                val newClip = effectiveClipFactory(openFmt)
                                clip = newClip
                                newClip.open(openFmt, pcmBytes, 0, pcmBytes.size)
                            } else {
                                val newClip = effectiveClipFactory(format)
                                clip = newClip
                                newClip.open(encoded)
                            }
                        } else {
                            AudioSystem.getAudioInputStream(pcmFormat, encoded).use { decoded ->
                                if (isSfx) {
                                    val bytes = decoded.readAllBytes()
                                    val baseCached = CachedPcm(pcmFormat, bytes)
                                    if (bytes.size <= 2_500_000) sfxPcmCache[cue] = baseCached
                                    val (openFmt, pcmBytes) = transformSfxPcm(baseCached, command.pitch, command.pan)
                                    val newClip = effectiveClipFactory(openFmt)
                                    clip = newClip
                                    newClip.open(openFmt, pcmBytes, 0, pcmBytes.size)
                                } else {
                                    val newClip = effectiveClipFactory(pcmFormat)
                                    clip = newClip
                                    newClip.open(decoded)
                                }
                            }
                        }
                    }
                }
            }

            if (released) {
                try { clip?.close() } catch (_: Exception) {}
                return
            }

            val readyClip = clip ?: return
            val handle = ClipPlaybackHandle(readyClip)
            val playing = Playing(
                handle = handle,
                cueGain = command.gain,
                loop = command.loop,
                loopStartMs = command.loopStartMs,
                loopEndMs = command.loopEndMs,
                envelope = if (command.fadeMs > 0) 0f else 1f
            )
            if (allowPolyphony) {
                val voices = polyphonicSfx.computeIfAbsent(key) { CopyOnWriteArrayList() }
                voices.toList().forEach { prev ->
                    if (!prev.handle.isRunning && prev.handle.framePosition >= prev.handle.frameLength) {
                        if (voices.remove(prev)) {
                            try { prev.handle.close() } catch (_: Exception) {}
                        }
                    }
                }
                while (voices.size >= MAX_SFX_VOICES_PER_CUE) {
                    val oldest = voices.removeAt(0)
                    try {
                        oldest.handle.stop()
                        oldest.handle.close()
                    } catch (_: Exception) {}
                }
                voices.add(playing)
            } else {
                active[key] = playing
            }
            applyGain(command.type, playing)
            if (command.loop) handle.loopContinuously(command.loopStartMs, command.loopEndMs) else handle.start()
            if (command.fadeMs > 0) {
                fade(command.type, playing, 1f, command.fadeMs)
            }
        } catch (error: Exception) {
            try { clip?.close() } catch (_: Exception) {}
            if (reported.add(cue)) System.err.println("Starborn audio '$cue': ${error.message}")
        }
    }

    private fun fade(type: AudioCueType, playing: Playing, target: Float, duration: Long, done: () -> Unit = {}) {
        val version = ++playing.fadeVersion
        val start = playing.envelope
        val steps = (duration.coerceIn(0, 10_000) / 25).toInt().coerceAtLeast(1)
        val worker = workerFor(type)
        val equalPower = type == AudioCueType.MUSIC || type == AudioCueType.AMBIENT
        for (step in 1..steps) {
            try {
                worker.schedule({
                    if (!released && playing.fadeVersion == version && playing.handle.isOpen) {
                        val progress = step.toDouble() / steps.toDouble()
                        val factor = if (equalPower) {
                            if (target >= start) {
                                kotlin.math.sin(progress * Math.PI / 2.0).toFloat()
                            } else if (target <= 0.001f) {
                                val halfCos = 0.5 * (1.0 + kotlin.math.cos(progress * Math.PI))
                                (1.0 - halfCos * halfCos).toFloat()
                            } else {
                                (1.0 - kotlin.math.cos(progress * Math.PI / 2.0)).toFloat()
                            }
                        } else {
                            progress.toFloat()
                        }
                        playing.envelope = start + (target - start) * factor
                        applyGain(type, playing)
                        if (step == steps) done()
                    }
                }, duration.coerceIn(0, 10_000) * step / steps, TimeUnit.MILLISECONDS)
            } catch (_: java.util.concurrent.RejectedExecutionException) {}
        }
    }

    private fun fadeLayer(type: AudioCueType, target: Float, duration: Long) {
        val version = (layerVersions[type] ?: 0) + 1
        layerVersions[type] = version
        val start = layerGains[type] ?: 1f
        val steps = (duration.coerceIn(0, 10_000) / 25).toInt().coerceAtLeast(1)
        val worker = workerFor(type)
        for (step in 1..steps) {
            try {
                worker.schedule({
                    if (!released && layerVersions[type] == version) {
                        layerGains[type] = start + (target.coerceIn(0f, 1f) - start) * step / steps
                        active.forEach { (key, playing) -> if (key.first == type) applyGain(type, playing) }
                        polyphonicSfx.forEach { (key, voices) -> if (key.first == type) voices.forEach { applyGain(type, it) } }
                    }
                }, duration.coerceIn(0, 10_000) * step / steps, TimeUnit.MILLISECONDS)
            } catch (_: java.util.concurrent.RejectedExecutionException) {}
        }
    }

    private fun refreshAmbientCoexistenceGains() {
        active.forEach { (key, playing) ->
            if (key.first == AudioCueType.AMBIENT) {
                applyGain(AudioCueType.AMBIENT, playing)
            }
        }
    }

    private fun applyGain(type: AudioCueType, playing: Playing) {
        if (!playing.handle.isOpen) return
        val master = if (isMuted) 0f else masterGain
        val coexistenceTrim = if (playing.managedBed) .45f * ambientDipGain
            else if (type == AudioCueType.AMBIENT && active.keys.any { it.first == AudioCueType.MUSIC }) 0.50f else 1f
        val transientTrim = if (type == AudioCueType.MUSIC && playing.outgoingMusicGain == null) transientMusicDuckMultiplier else 1f
        val layerGain = playing.outgoingMusicGain ?: layerGains[type] ?: 1f
        val busTrim = when (type) {
            AudioCueType.UI -> 0.68f
            AudioCueType.BATTLE -> 0.80f
            else -> 1f
        }
        val volume = (master * (userGains[type] ?: 1f) * busTrim * layerGain * playing.cueGain * playing.envelope * coexistenceTrim * transientTrim).coerceIn(0f, 1f)
        playing.handle.applyLinearVolume(volume)
    }

    fun isPlaying(type: AudioCueType, cueId: String): Boolean {
        val key = type to normalize(cueId)
        val single = active[key]
        if (single != null && single.handle.isOpen && single.handle.isRunning) return true
        return polyphonicSfx[key]?.any { it.handle.isOpen && it.handle.isRunning } == true
    }

    fun isStreamingActive(type: AudioCueType, cueId: String): Boolean {
        val key = type to normalize(cueId)
        val single = active[key] ?: return false
        return single.handle.isStreaming && single.handle.isOpen && single.handle.isRunning
    }

    fun activeVoiceCount(type: AudioCueType, cueId: String): Int {
        val key = type to normalize(cueId)
        val polyCount = polyphonicSfx[key]?.count { it.handle.isOpen && it.handle.isRunning } ?: 0
        val singleCount = if (active[key]?.let { it.handle.isOpen && it.handle.isRunning } == true) 1 else 0
        return polyCount + singleCount
    }

    fun activeCues(type: AudioCueType): List<String> =
        (active.keys.filter { it.first == type }.map { it.second } +
            polyphonicSfx.entries.filter { it.key.first == type && it.value.any { v -> v.handle.isOpen && v.handle.isRunning } }.map { it.key.second })
            .distinct()

    fun isPcmCached(cueId: String): Boolean =
        sfxPcmCache.containsKey(normalize(cueId))

    fun fadingOutCount(): Int = fadingOutHandles.size

    override fun release() {
        released = true
        onHaptic = null
        onPulse = null
        musicWorker.shutdownNow()
        sfxWorker.shutdownNow()
        audioLoader.shutdownNow()
        active.values.forEach {
            try {
                it.handle.stop()
                it.handle.close()
            } catch (_: Exception) {}
        }
        active.clear()
        polyphonicSfx.values.forEach { voices ->
            voices.forEach {
                try {
                    it.handle.stop()
                    it.handle.close()
                } catch (_: Exception) {}
            }
        }
        polyphonicSfx.clear()
        fadingOutHandles.forEach { handle ->
            try {
                handle.stop()
                handle.close()
            } catch (_: Exception) {}
        }
        fadingOutHandles.clear()
        sfxPcmCache.clear()
    }

    private fun transformSfxPcm(cached: CachedPcm, pitch: Float, pan: Float): Pair<AudioFormat, ByteArray> {
        val resampled = if (kotlin.math.abs(pitch.coerceIn(0.5f, 2.0f) - 1.0f) >= 0.01f) {
            resamplePcm(cached, pitch)
        } else {
            cached.bytes
        }
        val clampedPan = pan.coerceIn(-1f, 1f)
        if (kotlin.math.abs(clampedPan) < 0.01f || cached.format.sampleSizeInBits != 16 || cached.format.isBigEndian) {
            return cached.format to resampled
        }
        val angle = (clampedPan + 1.0) * (Math.PI / 4.0)
        val root2 = 1.41421356
        val gainL = (kotlin.math.cos(angle) * root2).toFloat().coerceIn(0f, 1f)
        val gainR = (kotlin.math.sin(angle) * root2).toFloat().coerceIn(0f, 1f)

        if (cached.format.channels == 1) {
            // Upmix mono 16-bit PCM to stereo 16-bit PCM so directional pan works on mono SFX too
            val totalFrames = resampled.size / 2
            val stereoBytes = ByteArray(totalFrames * 4)
            var inIdx = 0
            var outIdx = 0
            for (f in 0 until totalFrames) {
                val lo = resampled[inIdx].toInt() and 0xFF
                val hi = resampled[inIdx + 1].toInt()
                val s = ((hi shl 8) or lo).toShort().toFloat()
                val sl = (s * gainL).toInt().coerceIn(-32768, 32767)
                val sr = (s * gainR).toInt().coerceIn(-32768, 32767)
                stereoBytes[outIdx] = (sl and 0xFF).toByte()
                stereoBytes[outIdx + 1] = ((sl ushr 8) and 0xFF).toByte()
                stereoBytes[outIdx + 2] = (sr and 0xFF).toByte()
                stereoBytes[outIdx + 3] = ((sr ushr 8) and 0xFF).toByte()
                inIdx += 2
                outIdx += 4
            }
            val stereoFmt = AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                cached.format.sampleRate,
                16,
                2,
                4,
                cached.format.sampleRate,
                false
            )
            return stereoFmt to stereoBytes
        } else if (cached.format.channels == 2) {
            val outBytes = ByteArray(resampled.size)
            var idx = 0
            while (idx + 3 < resampled.size) {
                val l0 = resampled[idx].toInt() and 0xFF
                val l1 = resampled[idx + 1].toInt()
                val r0 = resampled[idx + 2].toInt() and 0xFF
                val r1 = resampled[idx + 3].toInt()
                val sl = ((((l1 shl 8) or l0).toShort().toFloat()) * gainL).toInt().coerceIn(-32768, 32767)
                val sr = ((((r1 shl 8) or r0).toShort().toFloat()) * gainR).toInt().coerceIn(-32768, 32767)
                outBytes[idx] = (sl and 0xFF).toByte()
                outBytes[idx + 1] = ((sl ushr 8) and 0xFF).toByte()
                outBytes[idx + 2] = (sr and 0xFF).toByte()
                outBytes[idx + 3] = ((sr ushr 8) and 0xFF).toByte()
                idx += 4
            }
            return cached.format to outBytes
        }
        return cached.format to resampled
    }

    private fun resamplePcm(cached: CachedPcm, pitch: Float): ByteArray {
        val clampedPitch = pitch.coerceIn(0.5f, 2.0f)
        if (kotlin.math.abs(clampedPitch - 1.0f) < 0.01f) {
            return cached.bytes
        }
        val format = cached.format
        val channels = format.channels
        val bytesPerSample = 2
        val frameSize = channels * bytesPerSample
        val totalFrames = cached.bytes.size / frameSize
        if (totalFrames <= 1) return cached.bytes

        val outFrames = (totalFrames / clampedPitch).toInt().coerceAtLeast(1)
        val outBytes = ByteArray(outFrames * frameSize)

        val srcShorts = ShortArray(totalFrames * channels)
        var byteIdx = 0
        for (i in srcShorts.indices) {
            val b0 = cached.bytes[byteIdx].toInt() and 0xFF
            val b1 = cached.bytes[byteIdx + 1].toInt()
            srcShorts[i] = ((b1 shl 8) or b0).toShort()
            byteIdx += 2
        }

        var outByteIdx = 0
        for (f in 0 until outFrames) {
            val srcPos = f * clampedPitch
            val srcFrame0 = srcPos.toInt().coerceIn(0, totalFrames - 1)
            val srcFrame1 = (srcFrame0 + 1).coerceIn(0, totalFrames - 1)
            val fraction = (srcPos - srcFrame0).coerceIn(0.0f, 1.0f)

            for (ch in 0 until channels) {
                val s0 = srcShorts[srcFrame0 * channels + ch].toFloat()
                val s1 = srcShorts[srcFrame1 * channels + ch].toFloat()
                val interpolated = (s0 + (s1 - s0) * fraction).toInt().coerceIn(-32768, 32767)

                outBytes[outByteIdx] = (interpolated and 0xFF).toByte()
                outBytes[outByteIdx + 1] = ((interpolated ushr 8) and 0xFF).toByte()
                outByteIdx += 2
            }
        }
        return outBytes
    }

    companion object {
        const val MAX_SFX_VOICES_PER_CUE = 4
        const val STREAM_CHUNK_BYTES = 4_096
        private const val STREAM_LINE_BUFFER_BYTES = 16_384

        internal fun createStreamingForTest(
            assetProvider: AssetProvider,
            streamLineFactory: (AudioFormat) -> SourceDataLine,
            clipFactory: ((AudioFormat) -> Clip)? = null
        ): DesktopAudioDriver = DesktopAudioDriver(
            assetProvider = assetProvider,
            prewarmDefaults = false,
            customClipFactory = clipFactory,
            customStreamLineFactory = streamLineFactory
        )

        val DEFAULT_PREWARM_CUES = listOf(
            "ui_click", "ui_back", "ui_confirm", "ui_error", "ui_room_move", "ui_title_start",
            "sfx_ui_button_click", "sfx_ui_cancel", "sfx_ui_confirm", "sfx_ui_tab_switch",
            "sfx_ui_menu_open", "sfx_ui_turn_ready", "sfx_ui_wall_bump",
            "sfx_step_metal", "sfx_step_stone", "sfx_step_gravel", "sfx_step_water", "sfx_step_foliage",
            "sfx_combat_impact_sub", "sfx_combat_impact_crit_sweetener",
            "sfx_combat_blaster_fire", "sfx_combat_heavy_wrench", "sfx_combat_plasma_arc", "sfx_combat_phase_blade",
            "sfx_combat_orion_pulse", "sfx_combat_orion_disruption", "sfx_combat_retreat",
            "sfx_combat_shield_deflect", "sfx_combat_transition_slam", "sfx_warden_entry",
            "sfx_combat_enemy_screech", "sfx_combat_robot_stomp", "sfx_combat_enemy_melee_slash",
            "sfx_combat_enemy_bite", "sfx_combat_enemy_spit_acid", "sfx_combat_enemy_spore_blast",
            "sfx_combat_enemy_drone_pulse", "sfx_combat_enemy_heavy_slam", "sfx_combat_enemy_gunshot",
            "sfx_combat_enemy_void_blast", "sfx_combat_enemy_flamethrower",
            "sfx_combat_miss_whoosh", "sfx_combat_resisted_hit", "sfx_combat_enemy_ko", "sfx_combat_ally_down",
            "sfx_combat_momentum_ready", "sfx_combat_telegraph_warn", "sfx_combat_brace_prompt", "sfx_combat_brace_parry",
            "sfx_combat_opening_mark", "sfx_combat_opening_payoff", "sfx_combat_mirror_reflect",
            "sfx_combat_dot_tick", "sfx_combat_hot_tick", "sfx_combat_level_up",
            "sfx_skill_shock_arc", "sfx_skill_cryo_freeze", "sfx_skill_plasma_blast", "sfx_skill_shockwave_slam",
            "sfx_skill_precision_shot", "sfx_skill_acid_burn", "sfx_skill_source_harmonic", "sfx_skill_heal",
            "sfx_skill_shield_up", "sfx_skill_smoke_cloak", "sfx_skill_power_up", "sfx_skill_target_scan",
            "sfx_skill_psionic_silence", "sfx_skill_prism_lance",
            "wpn_nova_resonance_shot", "wpn_zeke_body_impact", "wpn_orion_bowl_resonance",
            "wpn_gh0st_wire_slash", "wpn_ollie_slingshot",
            "battle_start", "shield_break", "battle_weakness_resolve", "battle_stability_shatter", "battle_erosion_warning",
            "sfx_ui_item_pickup", "sfx_ui_equip_item", "sfx_ui_error",
            "sfx_ui_save_confirm", "sfx_ui_skill_unlock", "sfx_shop_transaction",
            "quest_new_stinger", "quest_complete_stinger", "quest_update_tick",
            "sfx_door_airlock_open", "sfx_door_airlock_close", "sfx_door_unlock",
            "sfx_bunk_light_on", "sfx_bunk_light_off", "sfx_datapad_read", "sfx_tape_insert",
            "sfx_terminal_boot", "sfx_terminal_hack_success", "sfx_forage_gather", "sfx_scavenge_metal",
            "sfx_loot_cache", "sfx_loot_crate_open", "sfx_path_cleared",
            "sfx_cooking_sizzle", "sfx_tinkering_ratchet", "sfx_tinkering_wrench", "sfx_workshop_success",
            "sfx_jed_bench_taps", "sfx_astra_intake", "sfx_left_boot", "sfx_w6_four_steps",
            "sfx_fishing_cast", "sfx_fishing_splash", "sfx_fishing_bite", "sfx_fishing_warning", "sfx_fishing_snap", "sfx_fishing_catch",
            "sfx_arcade_coin_insert", "sfx_arcade_jump", "sfx_arcade_laser", "sfx_arcade_game_over",
            "sfx_arcade_ship_burst", "sfx_arcade_probe_boost", "sfx_arcade_probe_drill",
            "sfx_rest_chime", "sfx_chime_splice",
            "sfx_w1_projector_tin_tap", "sfx_w1_cutter_seam_resonance", "sfx_w1_roll_tag_restore",
            "sfx_w1_printer_ribbon_stop", "sfx_w1_wave_cancel_null", "sfx_w1_chime_harmonic_lock",
            "sfx_w1_wrench_brake_strain", "sfx_w1_lift_clamp_release", "sfx_w1_lift_shutters_seal",
            "sfx_w1_distant_lamp_click",
            "voice_murmur_nova_01", "voice_murmur_nova_02", "voice_murmur_nova_03", "voice_murmur_nova_04",
            "voice_murmur_orion_01", "voice_murmur_orion_02", "voice_murmur_orion_03", "voice_murmur_orion_04",
            "voice_murmur_zeke_01", "voice_murmur_zeke_02", "voice_murmur_zeke_03", "voice_murmur_zeke_04",
            "voice_murmur_gh0st_01", "voice_murmur_gh0st_02", "voice_murmur_gh0st_03", "voice_murmur_gh0st_04",
            "voice_murmur_female_01", "voice_murmur_female_02", "voice_murmur_female_03", "voice_murmur_female_04",
            "voice_murmur_male_01", "voice_murmur_male_02", "voice_murmur_male_03", "voice_murmur_male_04",
            "voice_murmur_machine_01", "voice_murmur_machine_02", "voice_murmur_machine_03", "voice_murmur_machine_04"
        )
    }
}

internal fun AudioDriver.hasCue(cueId: String): Boolean =
    (this as? DesktopAudioDriver)?.hasCue(cueId) ?: false

internal fun AudioDriver.currentMusicPositionMs(expectedCueId: String? = null): Long? =
    (this as? DesktopAudioDriver)?.currentMusicPositionMs(expectedCueId)

internal fun AudioDriver.restartCurrentMusicFromStart(expectedCueId: String? = null) {
    (this as? DesktopAudioDriver)?.restartCurrentMusicFromStart(expectedCueId)
}

internal fun AudioDriver.setMusicPausedForOverlay(paused: Boolean, expectedCueId: String? = null) {
    (this as? DesktopAudioDriver)?.setMusicPausedForOverlay(paused, expectedCueId)
}
