package com.example.starborn.feature.fishing.ui

import android.content.Context
import com.example.starborn.ui.haptics.Haptics

class FishingHaptics(private val context: Context) {

    fun cast() {
        Haptics.mechanicalClick(context, scale = 0.65f)
    }

    fun nibble() {
        Haptics.microTick(context, scale = 0.42f)
    }

    fun bite() {
        Haptics.heavyImpact(context, intensity = 0.82f)
    }

    fun hookset() {
        Haptics.lockIn(context)
    }

    fun reelTick(tension: Float) {
        val t = tension.coerceIn(0f, 1f)
        if (t >= 0.76f) {
            Haptics.mechanicalClick(context, scale = (0.55f + (t - 0.76f) * 1.8f).coerceIn(0.55f, 1f))
        } else {
            Haptics.microTick(context, scale = (0.25f + t * 0.55f).coerceIn(0.25f, 0.80f))
        }
    }

    fun warning() {
        Haptics.rejectDouble(context)
    }

    fun lineSnap() {
        Haptics.shieldShatter(context)
    }

    fun catchSuccess() {
        Haptics.lockIn(context)
    }
}
