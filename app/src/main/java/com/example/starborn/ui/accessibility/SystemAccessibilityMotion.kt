package com.example.starborn.ui.accessibility

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Observes Android's OS-level `ANIMATOR_DURATION_SCALE` setting ("Remove animations" in
 * Accessibility Settings) without overwriting the player's persisted UserSettings preferences.
 */
@Composable
fun rememberSystemReducedMotion(): State<Boolean> {
    val context = LocalContext.current.applicationContext
    val state = remember(context) {
        mutableStateOf(readSystemReducedMotion(context))
    }
    DisposableEffect(context) {
        val uri = runCatching {
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        }.getOrNull()
        if (uri == null) {
            onDispose { }
        } else {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    state.value = readSystemReducedMotion(context)
                }
            }
            val registered = runCatching {
                context.contentResolver.registerContentObserver(uri, false, observer)
                true
            }.getOrDefault(false)
            state.value = readSystemReducedMotion(context)
            onDispose {
                if (registered) {
                    runCatching { context.contentResolver.unregisterContentObserver(observer) }
                }
            }
        }
    }
    return state
}

private fun readSystemReducedMotion(context: android.content.Context): Boolean =
    runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)
