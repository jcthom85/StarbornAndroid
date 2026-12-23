@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example.starborn.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.Density
import com.example.starborn.desktop.ui.DesktopStarbornTheme
import com.example.starborn.desktop.ui.DesktopTuningPuzzleDialog
import java.awt.event.KeyEvent
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DesktopSprintP1PuzzleTerminalTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun allSevenPuzzlesRenderInsideCalibrationTerminalShell() = withServices { services ->
        val puzzles = services.worldDataSource.loadTuningPuzzles()
        assertEquals(7, puzzles.size)
        for (puzzle in puzzles) {
            compose.setContent {
                DesktopStarbornTheme {
                    DesktopTuningPuzzleDialog(
                        services = services,
                        puzzle = puzzle,
                        onSuccess = {},
                        onDismiss = {}
                    )
                }
            }
            compose.onNodeWithText("CALIBRATION TERMINAL").assertExists()
            compose.onNodeWithText(puzzle.title).assertExists()
            compose.waitForIdle()
            val outDir = java.io.File("build/reports/puzzle-review").apply { mkdirs() }
            javax.imageio.ImageIO.write(
                compose.onNodeWithTag("calibration-terminal-dialog").captureToImage().toAwtImage(),
                "png",
                java.io.File(outDir, "terminal-${puzzle.id}.png")
            )
        }
    }

    @Test
    fun counterTuneCompletesMouseFreeWithKeyboardAndShowsUnitReadouts() = withServices { services ->
        val puzzle = services.worldDataSource.loadTuningPuzzles().single { it.id == "w1_echo_counter_tune" }
        var completed = false
        var finalValues: Map<String, Float>? = null

        compose.setContent {
            DesktopStarbornTheme {
                DesktopTuningPuzzleDialog(
                    services = services,
                    puzzle = puzzle,
                    onSuccess = { completed = true },
                    onDismiss = {},
                    onValues = { finalValues = it }
                )
            }
        }

        // Initial stage 1: 52 kHz -> target 87 kHz (7 coarse steps of +5 via 'E' = +35 -> 87 kHz)
        compose.waitForIdle()
        compose.onNodeWithText("52 kHz").assertExists()
        compose.onNodeWithText("farther apart", substring = true).assertExists()
        compose.onNodeWithText("Raise the sweep", substring = true).assertDoesNotExist()
        compose.onNodeWithTag("counter-tune-hint").performClick()
        compose.onNodeWithText("Raise the sweep", substring = true).assertExists()
        compose.onNodeWithTag("counter-tune-hint").performClick()
        compose.onNodeWithTag("counter-tune-advance").assertIsNotEnabled()
        val dialog = compose.onNodeWithTag("calibration-terminal-dialog")
        dialog.performKeyInput { pressKey(Key.H) }
        compose.onNodeWithText("Raise the sweep", substring = true).assertExists()
        dialog.performKeyInput {
            repeat(7) { pressKey(Key.E) }
        }
        compose.onNodeWithText("87 kHz").assertExists()
        compose.onNodeWithTag("counter-tune-advance").assertIsEnabled()

        // Press Enter (Gamepad A) to lock Stage 1 -> advances to Stage 2 (35% -> target 68%)
        dialog.performKeyInput { pressKey(Key.Enter) }
        compose.onNodeWithText("35%").assertExists()
        dialog.performKeyInput {
            repeat(6) { pressKey(Key.E) }       // +30 -> 65%
            repeat(3) { pressKey(Key.DirectionRight) } // +3 -> 68%
        }
        compose.onNodeWithText("68%").assertExists()

        // Press Enter (Gamepad A) to lock Stage 2 -> advances to Stage 3 (0° -> target 180°)
        dialog.performKeyInput { pressKey(Key.Enter) }
        compose.onNodeWithText("0°").assertExists()
        dialog.performKeyInput {
            repeat(7) { pressKey(Key.E) }       // 7 * 25° = 175°
        }
        compose.onNodeWithText("RETURN · QUIET").assertExists()
        compose.onNodeWithText("The waves cancel.", substring = true).assertExists()
        dialog.performKeyInput {
            pressKey(Key.DirectionRight)        // +5° = 180°
            pressKey(Key.Enter)                 // Engage handshake!
        }

        compose.runOnIdle {
            assertTrue("CounterTunePanel should complete mouse-free via keyboard/gamepad keys", completed)
            assertNotNull(finalValues)
            assertEquals(87f, finalValues!!["frequency"]!!, 0.01f)
            assertEquals(68f, finalValues!!["coolant"]!!, 0.01f)
            assertEquals(180f, finalValues!!["ground_phase"]!!, 0.01f)
        }
    }

    @Test
    fun prismOpticsAndChronoCoilSupportSteppersKeyboardNavigationAndFailureFeedback() = withServices { services ->
        // 1. Prism Optics: 45->135 (+90), freq 40->92 (+52), lux 20->64 (+44)
        val prism = services.worldDataSource.loadTuningPuzzles().single { it.id == "w2_biolum_matrix_tune" }
        var prismSolved = false
        compose.setContent {
            DesktopStarbornTheme {
                DesktopTuningPuzzleDialog(
                    services = services,
                    puzzle = prism,
                    onSuccess = { prismSolved = true },
                    onDismiss = {}
                )
            }
        }
        // Fine-tune stepper works by click
        compose.onNodeWithTag("prism-inc-angle").performClick()
        compose.onNodeWithText("46° · Left").assertExists()

        val dialog = compose.onNodeWithTag("calibration-terminal-dialog")
        // Attempt early confirm -> surfaces failureHint without completing
        dialog.performKeyInput { pressKey(Key.Enter) }
        compose.onNodeWithText(prism.failureHint!!).assertExists()
        compose.runOnIdle { assertFalse(prismSolved) }

        // Tune all 3 rows via keyboard/gamepad coarse ('E' = +8) + fine Right (+1)
        dialog.performKeyInput {
            // Row 0 (angle: 46 -> 135 = +89 = 11*8 + 1)
            repeat(11) { pressKey(Key.E) }
            pressKey(Key.DirectionRight)
            // Row 1 (freq: 40 -> 92 = +52 = 6*8 + 4)
            pressKey(Key.DirectionDown)
            repeat(6) { pressKey(Key.E) }
            repeat(4) { pressKey(Key.DirectionRight) }
            // Row 2 (lux: 20 -> 64 = +44 = 5*8 + 4)
            pressKey(Key.DirectionDown)
            repeat(5) { pressKey(Key.E) }
            repeat(4) { pressKey(Key.DirectionRight) }
            pressKey(Key.Enter)
        }
        compose.runOnIdle { assertTrue("PrismOpticsPanel should complete via keyboard/D-Pad", prismSolved) }

        // 2. Chrono Coil: damping 15->45 (+30), pitch 140->108 (-32), dilation 90->240 (+150)
        val chrono = services.worldDataSource.loadTuningPuzzles().single { it.id == "w3_chrono_flux_tune" }
        var chronoSolved = false
        compose.setContent {
            DesktopStarbornTheme {
                DesktopTuningPuzzleDialog(
                    services = services,
                    puzzle = chrono,
                    onSuccess = { chronoSolved = true },
                    onDismiss = {}
                )
            }
        }
        compose.onNodeWithTag("chrono-inc-damping").performClick()
        compose.onNodeWithText("16%").assertExists()

        val chronoDialog = compose.onNodeWithTag("calibration-terminal-dialog")
        chronoDialog.performKeyInput {
            // Row 0 (damping: 16 -> 45 = +29 = 3*8 + 5)
            repeat(3) { pressKey(Key.E) }
            repeat(5) { pressKey(Key.DirectionRight) }
            // Row 1 (pitch: 140 -> 108 = -32 = 4 * -8 via 'Q')
            pressKey(Key.DirectionDown)
            repeat(4) { pressKey(Key.Q) }
            // Row 2 (dilation: 90 -> 240 = +150; baseStep=2, coarse=16 -> 9*16=144 + 3*2=150)
            pressKey(Key.DirectionDown)
            repeat(9) { pressKey(Key.E) }
            repeat(3) { pressKey(Key.DirectionRight) }
            pressKey(Key.Enter)
        }
        compose.runOnIdle { assertTrue("ChronoCoilPanel should complete via keyboard/D-Pad", chronoSolved) }
    }

    @Test
    fun choicePuzzleSupportsDpadSelectionConfirmAndEscapeAndStationGamepadContext() = withServices { services ->
        // Verify gamepad context mapping when station/tuning puzzle is open
        val openCtx = DesktopGamepadContext(
            screenState = DesktopScreenState.EXPLORATION,
            explorationMenuOrStationOpen = true
        )
        assertEquals(KeyEvent.VK_ENTER, DesktopGamepadService.resolveGamepadAwtKeyCode(DesktopGamepadButton.SOUTH, openCtx))
        assertEquals(KeyEvent.VK_ESCAPE, DesktopGamepadService.resolveGamepadAwtKeyCode(DesktopGamepadButton.EAST, openCtx))
        assertEquals(KeyEvent.VK_Q, DesktopGamepadService.resolveGamepadAwtKeyCode(DesktopGamepadButton.LEFT_SHOULDER, openCtx))
        assertEquals(KeyEvent.VK_E, DesktopGamepadService.resolveGamepadAwtKeyCode(DesktopGamepadButton.RIGHT_SHOULDER, openCtx))

        val choir = services.worldDataSource.loadTuningPuzzles().single { it.id == "source_harmonic_focus" }
        runBlocking {
            services.userSettingsStore.setScreenshakeDisabled(true)
            services.userSettingsStore.setFlashesDisabled(true)
        }
        val solved = AtomicBoolean(false)
        var dismissed = false
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.25f)) {
                DesktopStarbornTheme {
                    DesktopTuningPuzzleDialog(
                        services = services,
                        puzzle = choir,
                        onSuccess = { solved.set(true) },
                        onDismiss = { dismissed = true }
                    )
                }
            }
        }
        compose.waitForIdle()
        val dialog = compose.onNodeWithTag("calibration-terminal-dialog")
        dialog.performKeyInput { pressKey(Key.H) }
        compose.onNodeWithText(requireNotNull(choir.failureHint)).assertIsDisplayed()
        dialog.performKeyInput { pressKey(Key.H) }
        compose.onNodeWithText(requireNotNull(choir.failureHint)).assertDoesNotExist()
        // Row 0 (entry: -1 -> 0 -> 1 -> 2 = Measure III)
        // Row 1 (interval: -1 -> 0 -> 1 = Open Fifth)
        // Row 2 (breath: -1 -> 0 -> 1 = Shared Breath) -> Enter triggers 4-beat simulation & solves!
        dialog.performKeyInput {
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionRight)
            pressKey(Key.Enter)
        }
        compose.waitUntil(5_000) { solved.get() }

        // Verify Escape dismisses cleanly
        compose.setContent {}
        compose.waitForIdle()
        compose.setContent {
            DesktopStarbornTheme {
                DesktopTuningPuzzleDialog(
                    services = services,
                    puzzle = choir,
                    onSuccess = {},
                    onDismiss = { dismissed = true }
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("calibration-terminal-dialog").performKeyInput { pressKey(Key.Escape) }
        compose.runOnIdle { assertTrue("Escape / Gamepad B should dismiss terminal", dismissed) }
    }

    private fun withServices(block: (DesktopAppServices) -> Unit) {
        val dir = Files.createTempDirectory("sprint-p1-puzzle-terminal").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        try {
            block(services)
        } finally {
            compose.runOnIdle { services.close() }
            dir.deleteRecursively()
        }
    }
}
