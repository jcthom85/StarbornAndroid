package com.example.starborn.ui.cinematic

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class CarbonCinematicExit internal constructor(
    private val scope: CoroutineScope,
    private val onFadeOut: (Int) -> Unit,
    private val onReveal: (Int) -> Unit
) {
    private val opacity = Animatable(0f)
    private var exitingSceneId by mutableStateOf<String?>(null)
    val active: Boolean get() = exitingSceneId != null
    internal val alpha: Float get() = opacity.value

    fun finish(sceneId: String, complete: () -> Unit) {
        if (active) return
        exitingSceneId = sceneId
        scope.launch {
            val durationMs = 360
            onFadeOut(durationMs)
            opacity.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing))
            // Commit the room or dialogue change only after a black frame has been drawn.
            withFrameNanos { }
            complete()
        }
    }

    internal suspend fun revealAfterSceneChange(sceneId: String?) {
        val exiting = exitingSceneId ?: return
        if (sceneId == exiting) return
        val durationMs = 480
        onReveal(durationMs)
        opacity.animateTo(0f, tween(durationMs, easing = FastOutSlowInEasing))
        exitingSceneId = null
    }
}

@Composable
fun rememberCinematicExit(
    sceneId: String?,
    onFadeOut: (Int) -> Unit,
    onReveal: (Int) -> Unit
): CarbonCinematicExit {
    val latestFadeOut by rememberUpdatedState(onFadeOut)
    val latestReveal by rememberUpdatedState(onReveal)
    val scope = rememberCoroutineScope()
    val exit = remember(scope) { CarbonCinematicExit(scope, { latestFadeOut(it) }, { latestReveal(it) }) }
    LaunchedEffect(sceneId) { exit.revealAfterSceneChange(sceneId) }
    return exit
}

@Composable
fun CarbonCinematicExitCurtain(exit: CarbonCinematicExit) {
    if (!exit.active) return
    Box(
        Modifier.fillMaxSize()
            .zIndex(250f)
            .background(Color.Black.copy(alpha = exit.alpha))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            }
    )
}
