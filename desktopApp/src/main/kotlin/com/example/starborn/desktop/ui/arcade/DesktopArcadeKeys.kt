package com.example.starborn.desktop.ui.arcade

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.example.starborn.desktop.DesktopAction
import com.example.starborn.desktop.ui.LocalDesktopKeyBindings
import com.example.starborn.ui.arcade.ArcadeKeyAction
import com.example.starborn.ui.arcade.ArcadeKeyEvent
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import java.awt.KeyEventDispatcher
import java.awt.KeyboardFocusManager
import java.awt.event.KeyEvent
import java.beans.PropertyChangeListener

@Composable
internal fun DesktopArcadeKeys(onKey: (Int, Boolean) -> Unit) {
    val callback by rememberUpdatedState(onKey)
    DisposableEffect(Unit) {
        val manager = KeyboardFocusManager.getCurrentKeyboardFocusManager()
        val heldKeys = mutableSetOf<Int>()
        fun releaseHeldKeys() {
            heldKeys.toList().forEach { callback(it, false) }
            heldKeys.clear()
        }
        val focusListener = PropertyChangeListener { event ->
            if (event.newValue == null) releaseHeldKeys()
        }
        val dispatcher = KeyEventDispatcher { event ->
            if (event.id == KeyEvent.KEY_PRESSED || event.id == KeyEvent.KEY_RELEASED) {
                val pressed = event.id == KeyEvent.KEY_PRESSED
                if (pressed) heldKeys.add(event.keyCode) else heldKeys.remove(event.keyCode)
                callback(event.keyCode, pressed)
            }
            false
        }
        manager.addKeyEventDispatcher(dispatcher)
        manager.addPropertyChangeListener("activeWindow", focusListener)
        onDispose {
            releaseHeldKeys()
            manager.removePropertyChangeListener("activeWindow", focusListener)
            manager.removeKeyEventDispatcher(dispatcher)
        }
    }
}

@Composable
internal fun rememberDesktopArcadeKeyFlow(harmonicMode: Boolean = false): Flow<ArcadeKeyEvent> {
    val bindings = LocalDesktopKeyBindings.current
    val flow = remember {
        MutableSharedFlow<ArcadeKeyEvent>(
            extraBufferCapacity = 64,
            onBufferOverflow = BufferOverflow.DROP_OLDEST
        )
    }

    val northCode = bindings.awtKeyCode(DesktopAction.NORTH) ?: KeyEvent.VK_W
    val southCode = bindings.awtKeyCode(DesktopAction.SOUTH) ?: KeyEvent.VK_S
    val westCode = bindings.awtKeyCode(DesktopAction.WEST) ?: KeyEvent.VK_A
    val eastCode = bindings.awtKeyCode(DesktopAction.EAST) ?: KeyEvent.VK_D
    val interactCode = bindings.awtKeyCode(DesktopAction.INTERACT) ?: KeyEvent.VK_E

    val lane0Code = bindings.awtKeyCode(DesktopAction.ARCADE_LANE_1) ?: KeyEvent.VK_D
    val lane1Code = bindings.awtKeyCode(DesktopAction.ARCADE_LANE_2) ?: KeyEvent.VK_F
    val lane2Code = bindings.awtKeyCode(DesktopAction.ARCADE_LANE_3) ?: KeyEvent.VK_J
    val lane3Code = bindings.awtKeyCode(DesktopAction.ARCADE_LANE_4) ?: KeyEvent.VK_K

    DesktopArcadeKeys { keyCode, pressed ->
        val action: ArcadeKeyAction? = if (harmonicMode) {
            when (keyCode) {
                KeyEvent.VK_1, KeyEvent.VK_NUMPAD1, lane0Code -> ArcadeKeyAction.LANE_1
                KeyEvent.VK_2, KeyEvent.VK_NUMPAD2, lane1Code -> ArcadeKeyAction.LANE_2
                KeyEvent.VK_3, KeyEvent.VK_NUMPAD3, lane2Code -> ArcadeKeyAction.LANE_3
                KeyEvent.VK_4, KeyEvent.VK_NUMPAD4, lane3Code -> ArcadeKeyAction.LANE_4
                KeyEvent.VK_LEFT -> ArcadeKeyAction.LEFT
                KeyEvent.VK_DOWN -> ArcadeKeyAction.DOWN
                KeyEvent.VK_UP -> ArcadeKeyAction.UP
                KeyEvent.VK_RIGHT -> ArcadeKeyAction.RIGHT
                KeyEvent.VK_SPACE -> ArcadeKeyAction.PRIMARY
                KeyEvent.VK_ENTER -> ArcadeKeyAction.CONFIRM
                KeyEvent.VK_P -> ArcadeKeyAction.PAUSE
                KeyEvent.VK_ESCAPE -> ArcadeKeyAction.BACK
                else -> null
            }
        } else {
            when (keyCode) {
                KeyEvent.VK_LEFT, westCode -> ArcadeKeyAction.LEFT
                KeyEvent.VK_RIGHT, eastCode -> ArcadeKeyAction.RIGHT
                KeyEvent.VK_UP, northCode -> ArcadeKeyAction.UP
                KeyEvent.VK_DOWN, southCode -> ArcadeKeyAction.DOWN
                KeyEvent.VK_SPACE -> ArcadeKeyAction.PRIMARY
                interactCode, KeyEvent.VK_SHIFT -> ArcadeKeyAction.SECONDARY
                KeyEvent.VK_ENTER -> ArcadeKeyAction.CONFIRM
                KeyEvent.VK_P -> ArcadeKeyAction.PAUSE
                KeyEvent.VK_ESCAPE -> ArcadeKeyAction.BACK
                else -> null
            }
        }
        if (action != null) {
            flow.tryEmit(ArcadeKeyEvent(action, pressed))
        }
    }
    return flow
}
