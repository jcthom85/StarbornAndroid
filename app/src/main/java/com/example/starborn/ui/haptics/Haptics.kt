package com.example.starborn.ui.haptics

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat

enum class HapticType { TICK, SUCCESS, ALERT }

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

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun pulse(context: Context, type: HapticType) {
        val vibrator = resolveVibrator(context) ?: return
        val effect = when (type) {
            HapticType.TICK -> VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE)
            HapticType.SUCCESS -> VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE)
            HapticType.ALERT -> VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        vibrator.vibrate(effect)
    }

    /**
     * Tactile ramping micro-detent during a press-and-hold cinematic interaction.
     * Scales duration and amplitude smoothly with [progress] in 0f..1f.
     */
    fun chargeTick(context: Context, progress: Float, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        val clamped = progress.coerceIn(0f, 1f)
        val durationMs = (10L + (clamped * 12f).toLong()).coerceIn(10L, 24L)
        val amplitude = if (vibrator.hasAmplitudeControl()) {
            (48 + (clamped * 172f).toInt()).coerceIn(1, 255)
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
    }

    /** Crisp mechanical double-detent latch when a hold or tap interaction locks at 100%. */
    fun lockIn(context: Context, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(longArrayOf(0L, 18L, 32L, 38L), intArrayOf(0, 160, 0, 255), -1)
        } else {
            VibrationEffect.createWaveform(longArrayOf(0L, 18L, 32L, 38L), -1)
        }
        vibrator.vibrate(effect)
    }

    /** Heavy structural shockwave for violent cinematic smash cuts (e.g. Beast Strike, Pod Crash). */
    fun heavyImpact(context: Context, enabledOverride: Boolean = true) {
        if (!enabledOverride) return
        val vibrator = resolveVibrator(context) ?: return
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(longArrayOf(0L, 52L, 28L, 26L), intArrayOf(0, 255, 0, 145), -1)
        } else {
            VibrationEffect.createOneShot(68L, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        vibrator.vibrate(effect)
    }
}
