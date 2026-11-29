package com.example.starborn.desktop

import java.awt.event.KeyEvent
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DesktopSprint2GamepadAndSettingsTest {
    @Test
    fun defaultDesktopSettings_enablesControllerHapticsOutOfTheBox() = runBlocking {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "starborn-settings-test-${System.nanoTime()}").apply { mkdirs() }
        try {
            val store = DesktopUserSettingsStore(tempDir)
            val defaults = store.settings.first()
            assertFalse("Desktop controller rumble should be enabled by default", defaults.disableHaptics)
            store.close()
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun fishingAndFieldKitGamepadButtons_mapToJournalQuickCastAndBenchShortcuts() {
        val fishingCtx = DesktopGamepadContext(
            screenState = DesktopScreenState.FISHING,
            bindings = DesktopKeyBindings()
        )
        assertEquals(KeyEvent.VK_SPACE, DesktopGamepadService.resolveGamepadAwtKeyCode(DesktopGamepadButton.SOUTH, fishingCtx))
        assertEquals(KeyEvent.VK_J, DesktopGamepadService.resolveGamepadAwtKeyCode(DesktopGamepadButton.WEST, fishingCtx))
        assertEquals(KeyEvent.VK_R, DesktopGamepadService.resolveGamepadAwtKeyCode(DesktopGamepadButton.NORTH, fishingCtx))

        val kitCtx = DesktopGamepadContext(
            screenState = DesktopScreenState.FIELD_KIT,
            bindings = DesktopKeyBindings()
        )
        assertEquals(KeyEvent.VK_ENTER, DesktopGamepadService.resolveGamepadAwtKeyCode(DesktopGamepadButton.SOUTH, kitCtx))
        assertEquals(KeyEvent.VK_1, DesktopGamepadService.resolveGamepadAwtKeyCode(DesktopGamepadButton.WEST, kitCtx))
        assertEquals(KeyEvent.VK_2, DesktopGamepadService.resolveGamepadAwtKeyCode(DesktopGamepadButton.NORTH, kitCtx))
    }
}
