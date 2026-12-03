package com.example.starborn.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner

internal class ScreenAwakeRequests {
    private val requests = mutableStateMapOf<LifecycleOwner, Boolean>()

    fun report(owner: LifecycleOwner, keepAwake: Boolean) {
        requests[owner] = keepAwake
    }

    fun remove(owner: LifecycleOwner) {
        requests.remove(owner)
    }

    fun shouldKeepAwake(current: LifecycleOwner?): Boolean = current != null && requests[current] == true
}

internal val LocalScreenAwakeRequests = staticCompositionLocalOf<ScreenAwakeRequests?> { null }

@Composable
internal fun ReportScreenAwake(keepAwake: Boolean) {
    val requests = LocalScreenAwakeRequests.current ?: return
    val owner = LocalLifecycleOwner.current
    SideEffect { requests.report(owner, keepAwake) }
    DisposableEffect(requests, owner) {
        onDispose { requests.remove(owner) }
    }
}
