package com.example.starborn.ui.haptics

import com.example.starborn.domain.audio.SoundPulse
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat

enum class HapticType { TICK, SUCCESS, ALERT }

/**
 * Semantic tactile engine tailored for modern Linear Resonant Actuators (Pixel / flagship Android 11+)
 * using closed-loop [VibrationEffect.Composition] primitives, with amplitude-aware waveform fallbacks
 * for older devices so nothing ever degenerates into a flat pager buzz.
 */
object Haptics {

    @Volatile
    var enabled: Boolean = true

    @Suppress("DEPRECATION")
    private fun resolveVibrator(context: Context): Vibrator? {
        if (!enabled) return null
        val permissionGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.VIBRATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!permissionGranted) return null

        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        return vib?.takeIf { it.hasVibrator() }
    }

    private fun tryCompose(vibrator: Vibrator, block: VibrationEffect.Composition.() -> Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        return runCatching {
            val comp = VibrationEffect.startComposition()
            if (!comp.block()) return false
            vibrator.vibrate(comp.compose())
            true
        }.getOrDefault(false)
    }

    fun soundPattern(context: Context, pattern: SoundPulse, enabledOverride: Boolean) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        val times = LongArray(pattern.beats.size * 2)
        val strengths = IntArray(times.size)
        var end = 0
        pattern.beats.forEachIndexed { i, beat ->
            times[i * 2] = (beat.atMs - end).toLong()
            times[i * 2 + 1] = beat.lengthMs.toLong()
            strengths[i * 2 + 1] = (beat.phone * 255).toInt()
            end = beat.atMs + beat.lengthMs
        }
        if (Build.VERSION.SDK_INT >= 26 && vibrator.hasAmplitudeControl()) {
            vibrator.vibrate(VibrationEffect.createWaveform(times, strengths, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(times, -1)
        }
    }

    fun pulse(context: Context, type: HapticType) {
        when (type) {
            HapticType.TICK -> microTick(context)
            HapticType.SUCCESS -> confirmRise(context)
            HapticType.ALERT -> rejectDouble(context)
        }
    }

    /** Ultra-crisp sub-10ms tactile detent for pointer-down buttons, target reticle moves, and footsteps. */
    fun microTick(context: Context, scale: Float = 0.45f, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        val s = scale.coerceIn(0.15f, 1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        ) {
            if (tryCompose(vibrator) { addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, s); true }) return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        ) {
            if (tryCompose(vibrator) { addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s * 0.8f); true }) return
        }
        val amp = if (vibrator.hasAmplitudeControl()) (36 + (s * 80f).toInt()).coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
        vibrator.vibrate(VibrationEffect.createOneShot(8L, amp))
    }

    /** Crisp machined Carbon switch click for tab switches, radio PTT relays, and equip latches. */
    fun mechanicalClick(context: Context, scale: Float = 0.72f, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        val s = scale.coerceIn(0.2f, 1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
        ) {
            if (tryCompose(vibrator) { addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s); true }) return
        }
        val amp = if (vibrator.hasAmplitudeControl()) (75 + (s * 135f).toInt()).coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
        vibrator.vibrate(VibrationEffect.createOneShot(11L, amp))
    }

    /** Two-step rising mechanical confirmation latch. */
    fun confirmRise(context: Context, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_CLICK
            )
        ) {
            if (tryCompose(vibrator) {
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f)
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.82f, 22)
                    true
                }
            ) return
        }
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(longArrayOf(0L, 10L, 20L, 14L), intArrayOf(0, 95, 0, 190), -1)
        } else {
            VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        vibrator.vibrate(effect)
    }

    /** Double-impulse dull thud for blocked exits, insufficient AP, or denied actions. */
    fun rejectDouble(context: Context, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_THUD,
                VibrationEffect.Composition.PRIMITIVE_CLICK
            )
        ) {
            if (tryCompose(vibrator) {
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.78f)
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.52f, 38)
                    true
                }
            ) return
        }
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(longArrayOf(0L, 18L, 32L, 22L), intArrayOf(0, 195, 0, 130), -1)
        } else {
            VibrationEffect.createWaveform(longArrayOf(0L, 16L, 34L, 18L), -1)
        }
        vibrator.vibrate(effect)
    }

    /** Tight percussive contact punch for standard melee slashes, shots, and skill hits. */
    fun lightImpact(context: Context, intensity: Float = 0.78f, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        val s = intensity.coerceIn(0.25f, 1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_THUD
            )
        ) {
            if (tryCompose(vibrator) {
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (s * 0.92f).coerceIn(0.2f, 1f))
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (s * 0.65f).coerceIn(0.2f, 1f), 14)
                    true
                }
            ) return
        }
        val amp = if (vibrator.hasAmplitudeControl()) (110 + (s * 125f).toInt()).coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
        vibrator.vibrate(VibrationEffect.createOneShot(18L, amp))
    }

    /** Tactile ramping micro-detent during a press-and-hold or directional drag cinematic interaction. */
    fun chargeTick(context: Context, progress: Float, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped < 0.55f) {
            microTick(context, scale = 0.32f + clamped * 0.65f, enabledOverride = true)
        } else {
            mechanicalClick(context, scale = 0.45f + (clamped - 0.55f) * 1.1f, enabledOverride = true)
        }
    }

    /** Crisp mechanical double-detent latch when a hold or drag interaction locks at 100%. */
    fun lockIn(context: Context, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_THUD
            )
        ) {
            if (tryCompose(vibrator) {
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f)
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f, 28)
                    true
                }
            ) return
        }
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(longArrayOf(0L, 18L, 28L, 36L), intArrayOf(0, 170, 0, 255), -1)
        } else {
            VibrationEffect.createWaveform(longArrayOf(0L, 16L, 30L, 32L), -1)
        }
        vibrator.vibrate(effect)
    }

    /** Heavy structural shockwave for Crits, Boss Slams, Door Buckles, and Beast Strike. */
    fun heavyImpact(context: Context, enabledOverride: Boolean = true, intensity: Float = 1.0f) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        val s = intensity.coerceIn(0.35f, 1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_THUD,
                VibrationEffect.Composition.PRIMITIVE_CLICK
            )
        ) {
            if (tryCompose(vibrator) {
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s)
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s, 12)
                    if (s >= 0.72f) {
                        addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (s * 0.72f).coerceIn(0.2f, 1f), 38)
                    }
                    true
                }
            ) return
        }
        val effect = if (vibrator.hasAmplitudeControl()) {
            val a1 = (255f * s).toInt().coerceIn(60, 255)
            val a2 = (155f * s).toInt().coerceIn(40, 220)
            VibrationEffect.createWaveform(longArrayOf(0L, 42L, 24L, 26L), intArrayOf(0, a1, 0, a2), -1)
        } else {
            VibrationEffect.createOneShot((36L + (32f * s).toLong()), VibrationEffect.DEFAULT_AMPLITUDE)
        }
        vibrator.vibrate(effect)
    }

    /** Multi-impulse crystalline crack + sub-thud for Guard Breaks and Stability Shatters. */
    fun shieldShatter(context: Context, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_THUD,
                VibrationEffect.Composition.PRIMITIVE_TICK
            )
        ) {
            if (tryCompose(vibrator) {
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f)
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f, 16)
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.78f, 34)
                    addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.52f, 44)
                    true
                }
            ) return
        }
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 22L, 16L, 38L, 20L, 18L),
                intArrayOf(0, 255, 0, 230, 0, 130),
                -1
            )
        } else {
            VibrationEffect.createWaveform(longArrayOf(0L, 24L, 20L, 34L), -1)
        }
        vibrator.vibrate(effect)
    }

    /**
     * Shaped low-amplitude envelope tremor for sustained cinematic flyovers, launches,
     * ancient gate unsealing, and high-voltage power-cable surges.
     */
    fun sustainedRumble(
        context: Context,
        durationMs: Long,
        peakIntensity: Float = 0.55f,
        enabledOverride: Boolean = true
    ) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        if (!vibrator.hasAmplitudeControl()) {
            // Avoid harsh 2-second 100% buzz on non-amplitude ERM motors; give two subtle bookend pulses instead.
            vibrator.vibrate(VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE))
            return
        }
        val clampedMs = durationMs.coerceIn(180L, 4500L)
        val steps = (clampedMs / 90L).toInt().coerceIn(3, 40)
        val stepDur = clampedMs / steps
        val timings = LongArray(steps + 1)
        val amps = IntArray(steps + 1)
        timings[0] = 0L
        amps[0] = 0
        val peakAmp = (peakIntensity.coerceIn(0.15f, 1f) * 185f).toInt().coerceIn(24, 210)
        for (i in 1..steps) {
            val frac = (i - 0.5f) / steps.toFloat()
            // Smooth swell in (first 25%), Textured sustain, Smooth taper out (last 30%)
            val env = when {
                frac < 0.25f -> frac / 0.25f
                frac > 0.70f -> (1f - frac) / 0.30f
                else -> 1f
            }.coerceIn(0.08f, 1f)
            val flutter = if (i % 2 == 0) 1.0f else 0.78f
            timings[i] = stepDur
            amps[i] = (peakAmp * env * flutter).toInt().coerceIn(12, 225)
        }
        vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
    }
}
