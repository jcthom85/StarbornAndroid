package com.example.starborn.feature.arcade.games.harmonicpulse

import kotlin.math.abs

enum class HitRating(val points: Int, val harmonyDelta: Float, val label: String) {
    PERFECT(95, 3.5f, "PERFECT"),
    GREAT(60, 1.5f, "GREAT"),
    OK(25, 0f, "OK"),
    MISS(0, -8f, "MISS")
}

enum class PulseAudioEvent {
    NONE, HIT_NOTE, HIT_PERFECT, OVERDRIVE_TRIGGER, MISS_NOTE, TRACK_CLEAR, GAME_OVER
}

data class RhythmNote(
    val id: Int,
    val lane: Int, // 0 to 3
    var targetTime: Float, // seconds into song
    var y: Float = -0.05f, // Normalized playfield height
    var hit: Boolean = false,
    var missed: Boolean = false
)

data class HarmonicPulseInput(
    val tapLane0: Boolean = false,
    val tapLane1: Boolean = false,
    val tapLane2: Boolean = false,
    val tapLane3: Boolean = false
)

data class HarmonicPulseSnapshot(
    val score: Int,
    val multiplier: Int,
    val combo: Int,
    val maxCombo: Int,
    val harmony: Float, // 0f to 100f
    val overdriveSeconds: Float,
    val round: Int,
    val notes: List<RhythmNote>,
    val lastRating: HitRating?,
    val ratingTimer: Float,
    val gameOver: Boolean,
    val message: String,
    val elapsedSeconds: Float,
    val audioEvent: PulseAudioEvent = PulseAudioEvent.NONE,
    val songTimeSeconds: Float = 0f,
    val barBeat: Float = 0f,
    val strikeAges: List<Float> = emptyList(),
    val lastHitLane: Int = -1
)

class HarmonicPulseEngine(
    private val seed: Long = 0x534F5552L,
    private val bpm: Float = DEFAULT_BPM
) {
    companion object {
        const val STEP = 1f / 60f
        const val DEFAULT_BPM = 124f
        const val STRIKE_LINE_Y = 0.86f
        const val NOTE_FALL_DURATION = 1.4f // seconds from top to strike line
        const val LANES = 4
        const val TRACK_DURATION = 42f // seconds per song phase
        const val STRIKE_EFFECT_SECONDS = 0.32f

        // Consistent millisecond hit windows regardless of round scroll speed
        const val PERFECT_WINDOW_SEC = 0.058f
        const val GREAT_WINDOW_SEC = 0.105f
        const val OK_WINDOW_SEC = 0.150f
    }

    private var runSalt = 0L
    private var rng = seed
    private var score = 0
    private var multiplier = 1
    private var combo = 0
    private var maxCombo = 0
    private var harmony = 75f
    private var overdriveSeconds = 0f
    private var round = 1
    private var songTime = 0f
    private var lastRating: HitRating? = null
    private var lastHitLane = -1
    private var ratingTimer = 0f
    private var nextNoteId = 1

    private var prevInput = HarmonicPulseInput()
    private var pendingTaps = 0
    private var gameOver = false
    private var message = "THE SOURCE // HARMONIC RESONANCE START"
    private var elapsed = 0f
    private var accumulator = 0f
    private var currentAudioEvent = PulseAudioEvent.NONE

    private val notes = mutableListOf<RhythmNote>()
    private val strikeTimes = FloatArray(LANES)
    private val beatSeconds = 60f / bpm.coerceIn(60f, 220f)

    init {
        reset()
    }

    fun reset() = reset(randomizeSeed = false)

    fun reset(randomizeSeed: Boolean) {
        if (randomizeSeed) {
            runSalt = (runSalt + 1L) * -7046029254386353131L
            rng = seed xor runSalt
        } else {
            rng = seed
        }
        score = 0
        multiplier = 1
        combo = 0
        maxCombo = 0
        harmony = 75f
        overdriveSeconds = 0f
        round = 1
        songTime = 0f
        lastRating = null
        lastHitLane = -1
        ratingTimer = 0f
        nextNoteId = 1
        prevInput = HarmonicPulseInput()
        clearPendingTaps()
        strikeTimes.fill(Float.NEGATIVE_INFINITY)
        gameOver = false
        message = "THE SOURCE // HARMONIC RESONANCE START"
        elapsed = 0f
        accumulator = 0f
        currentAudioEvent = PulseAudioEvent.NONE
        notes.clear()
        generateInitialTrack()
    }

    private fun generateInitialTrack() {
        notes.clear()
        val eighthStep = beatSeconds * 0.5f
        val totalEighths = ((TRACK_DURATION - beatSeconds * 2f) / eighthStep).toInt()
        val eighthChance = when (round) {
            1 -> 0.16f
            2 -> 0.34f
            3 -> 0.52f
            else -> 0.68f
        }
        val chordChance = when (round) {
            1 -> 0.08f
            2 -> 0.22f
            else -> 0.32f
        }
        var lastLane = 0
        var stepIndex = 4
        while (stepIndex <= totalEighths) {
            val onDownbeat = stepIndex % 2 == 0
            val shouldSpawn = onDownbeat || randomFloat() < eighthChance
            if (shouldSpawn) {
                val t = stepIndex * eighthStep
                val lane = if (randomFloat() < 0.35f) {
                    (lastLane + if (randomFloat() < 0.5f) 1 else LANES - 1) % LANES
                } else {
                    (randomFloat() * LANES).toInt().coerceIn(0, LANES - 1)
                }
                lastLane = lane
                notes.add(RhythmNote(nextNoteId++, lane, t))

                if (onDownbeat && chordChance > 0f && randomFloat() < chordChance) {
                    val secondLane = (lane + 1 + (randomFloat() * 2).toInt()) % LANES
                    notes.add(RhythmNote(nextNoteId++, secondLane, t))
                }
            }
            stepIndex++
        }
    }

    fun advance(deltaSeconds: Float, input: HarmonicPulseInput) {
        advance(deltaSeconds, input, audioSongTimeSeconds = null)
    }

    fun queueTap(lane: Int) {
        if (lane in 0 until LANES) pendingTaps = pendingTaps or (1 shl lane)
    }

    fun clearPendingTaps() {
        pendingTaps = 0
    }

    fun advance(
        deltaSeconds: Float,
        input: HarmonicPulseInput,
        audioSongTimeSeconds: Float?
    ) {
        if (gameOver) return
        currentAudioEvent = PulseAudioEvent.NONE
        if (input.tapLane0 && !prevInput.tapLane0) queueTap(0)
        if (input.tapLane1 && !prevInput.tapLane1) queueTap(1)
        if (input.tapLane2 && !prevInput.tapLane2) queueTap(2)
        if (input.tapLane3 && !prevInput.tapLane3) queueTap(3)
        prevInput = input
        val clampedDelta = deltaSeconds.coerceIn(0f, .1f)
        accumulator = (accumulator + clampedDelta).coerceAtMost(.2f)
        val stepsToRun = (accumulator / STEP).toInt()
        if (stepsToRun <= 0) return

        val validAudioTarget = audioSongTimeSeconds?.takeIf { raw ->
            raw >= 0f && !(songTime < 2f && raw > 4f)
        }
        var stepIndex = 0
        while (accumulator >= STEP) {
            stepIndex++
            val interpolatedTarget = validAudioTarget?.let { endTarget ->
                val remainingSteps = (stepsToRun - stepIndex).coerceAtLeast(0)
                (endTarget - remainingSteps * STEP).coerceAtLeast(0f)
            }
            update(
                dt = STEP,
                targetSongTime = if (currentAudioEvent == PulseAudioEvent.TRACK_CLEAR) null else interpolatedTarget
            )
            accumulator -= STEP
        }
    }

    private fun update(dt: Float, targetSongTime: Float?) {
        elapsed += dt
        if (targetSongTime != null) {
            val predicted = songTime + dt
            val drift = targetSongTime - predicted
            if (songTime < 0.75f && targetSongTime < 1.2f) {
                songTime = targetSongTime.coerceAtLeast(songTime)
            } else if (abs(drift) > 0.30f) {
                songTime = (predicted + drift * 0.5f).coerceAtLeast(songTime)
            } else {
                val slew = (drift * 0.25f).coerceIn(-dt * 0.45f, dt * 0.45f)
                songTime = predicted + slew
            }
        } else {
            songTime += dt
        }

        if (ratingTimer > 0f) {
            ratingTimer = (ratingTimer - dt).coerceAtLeast(0f)
        }

        if (overdriveSeconds > 0f) {
            overdriveSeconds = (overdriveSeconds - dt).coerceAtLeast(0f)
            if (overdriveSeconds == 0f) {
                harmony = harmony.coerceAtMost(65f)
            }
        }

        val speedMultiplier = 1f + (round - 1) * 0.08f
        val noteFallSpeed = STRIKE_LINE_Y / NOTE_FALL_DURATION * speedMultiplier
        notes.forEach { note ->
            if (!note.hit && !note.missed) {
                note.y = STRIKE_LINE_Y - (note.targetTime - songTime) * noteFallSpeed
            }
        }

        val taps = pendingTaps
        clearPendingTaps()
        for (lane in 0 until LANES) {
            if (taps and (1 shl lane) != 0) processLaneTap(lane)
        }

        notes.forEach { note ->
            if (!note.hit && !note.missed && (songTime - note.targetTime) > OK_WINDOW_SEC + 0.025f) {
                note.missed = true
                lastHitLane = note.lane
                processHit(HitRating.MISS)
            }
        }

        if (songTime >= TRACK_DURATION && notes.all { it.hit || it.missed }) {
            completeTrack()
        }
    }

    private fun processLaneTap(lane: Int) {
        // Always pulse the receptor ring so every tap feels physically responsive
        strikeTimes[lane] = elapsed
        lastHitLane = lane

        val candidate = notes.filter { !it.hit && !it.missed && it.lane == lane }
            .minByOrNull { abs(it.targetTime - songTime) }

        if (candidate != null) {
            val timeError = abs(candidate.targetTime - songTime)
            val rating = when {
                timeError <= PERFECT_WINDOW_SEC -> HitRating.PERFECT
                timeError <= GREAT_WINDOW_SEC -> HitRating.GREAT
                timeError <= OK_WINDOW_SEC -> HitRating.OK
                else -> null
            }

            if (rating != null) {
                candidate.hit = true
                processHit(rating)
            } else if (timeError >= 0.30f) {
                combo = 0
                multiplier = 1
                harmony = (harmony - 3.5f).coerceIn(0f, 100f)
                lastRating = HitRating.MISS
                ratingTimer = 0.36f
                message = "OFF-BEAT TAP // STREAK RESET"
                currentAudioEvent = PulseAudioEvent.MISS_NOTE
            }
        } else {
            combo = 0
            multiplier = 1
            harmony = (harmony - 3.5f).coerceIn(0f, 100f)
            lastRating = HitRating.MISS
            ratingTimer = 0.36f
            message = "EMPTY CHANNEL // STREAK RESET"
            currentAudioEvent = PulseAudioEvent.MISS_NOTE
        }
    }

    private fun processHit(rating: HitRating) {
        lastRating = rating
        ratingTimer = 0.55f

        if (rating == HitRating.MISS) {
            combo = 0
            multiplier = 1
            harmony = (harmony + rating.harmonyDelta).coerceIn(0f, 100f)
            message = "HARMONY DISRUPTED // MISS"
            currentAudioEvent = PulseAudioEvent.MISS_NOTE

            if (harmony <= 0f) {
                gameOver = true
                message = "RESONANCE DESTABILIZATION // HARMONY COLLAPSE"
                currentAudioEvent = PulseAudioEvent.GAME_OVER
            }
            return
        }

        combo++
        if (combo > maxCombo) maxCombo = combo
        multiplier = (1 + combo / 12).coerceAtMost(4)
        if (overdriveSeconds > 0f) multiplier = (multiplier * 2).coerceAtMost(8)

        val pts = rating.points * multiplier
        score += pts
        harmony = (harmony + rating.harmonyDelta).coerceIn(0f, 100f)

        if (harmony >= 100f && overdriveSeconds <= 0f) {
            overdriveSeconds = 6.0f
            message = "HARMONIC OVERDRIVE ACTIVE // 2× SCORE SURGE!"
            currentAudioEvent = PulseAudioEvent.OVERDRIVE_TRIGGER
        } else {
            message = "${rating.label}! // +$pts PTS"
            // Reserve pitched chime stinger for 8-note combo milestones so the music melody shines clearly
            currentAudioEvent = if (rating == HitRating.PERFECT && combo % 8 == 0) {
                PulseAudioEvent.HIT_PERFECT
            } else {
                PulseAudioEvent.HIT_NOTE
            }
        }
    }

    private fun completeTrack() {
        round++
        val baseMult = (1 + combo / 12).coerceAtMost(4)
        val clearBonus = 2200 * baseMult
        score += clearBonus
        harmony = (harmony + 25f).coerceIn(0f, 100f)
        songTime = 0f
        strikeTimes.fill(Float.NEGATIVE_INFINITY)
        message = "RESONANCE LAYER ${round - 1} CLEARED // BONUS +$clearBonus PTS"
        currentAudioEvent = PulseAudioEvent.TRACK_CLEAR
        generateInitialTrack()
    }

    private fun randomFloat(): Float {
        rng = rng * 6364136223846793005L + 1442695040888963407L
        return (rng ushr 32).toFloat() / 4294967296.0f
    }

    fun snapshot() = HarmonicPulseSnapshot(
        score = score,
        multiplier = multiplier,
        combo = combo,
        maxCombo = maxCombo,
        harmony = harmony,
        overdriveSeconds = overdriveSeconds,
        round = round,
        notes = notes.filter { it.y in -0.1f..1.1f && !it.hit }.map { it.copy() },
        lastRating = lastRating,
        ratingTimer = ratingTimer,
        gameOver = gameOver,
        message = message,
        elapsedSeconds = elapsed,
        audioEvent = currentAudioEvent,
        songTimeSeconds = songTime,
        barBeat = (songTime / beatSeconds) % 4f,
        strikeAges = strikeTimes.map { (elapsed - it).coerceAtMost(STRIKE_EFFECT_SECONDS) },
        lastHitLane = lastHitLane
    )
}
