package com.example.starborn

import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.starborn.feature.combat.ui.components.CombatEncounterHeader
import com.example.starborn.feature.combat.ui.components.CombatPauseButton
import com.example.starborn.feature.combat.ui.components.TimedPromptOverlay
import com.example.starborn.feature.combat.viewmodel.CombatController
import com.example.starborn.ui.theme.StarbornTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CombatHeaderLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun bracePromptFitsLargeTextAndAcceptsTapsOutsideTheCard() {
        var tapCount = 0
        val prompt = CombatController.TimedPromptState(
            id = "test-brace",
            message = "Brace!",
            durationMillis = 1300L,
            type = CombatController.TimedWindowType.Defense(listOf("nova")),
            startedAt = SystemClock.elapsedRealtime()
        )
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.6f)) {
                StarbornTheme {
                    Box(Modifier.size(width = 300.dp, height = 460.dp)) {
                        TimedPromptOverlay(prompt, theme = null, highContrastMode = true) { tapCount++ }
                    }
                }
            }
        }
        compose.onNodeWithText("BRACE", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Tap anywhere to reduce damage", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("combat-timed-prompt").performTouchInput { click(Offset(12f, 12f)) }
        compose.runOnIdle { assertEquals(1, tapCount) }
    }

    @Test fun targetPromptKeepsTheBattlefieldAndPauseButtonInPlaceWithLargeText() {
        val targeting = mutableStateOf(false)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.6f)) {
                StarbornTheme {
                    Column(Modifier.width(300.dp)) {
                        CombatEncounterHeader(
                            locationTitle = if (targeting.value) "A very long name for a skill" else "Astra Simulation Deck",
                            statusText = if (targeting.value) "Choose an enemy" else "Hostile Contact",
                            targetMode = targeting.value,
                            onCancelTarget = if (targeting.value) ({ targeting.value = false }) else null,
                            highContrastMode = false,
                            modifier = Modifier.fillMaxWidth(),
                            actions = { CombatPauseButton({}, null, false, true) }
                        )
                        Box(Modifier.size(16.dp).testTag("battlefield"))
                    }
                }
            }
        }
        val battlefield = compose.onNodeWithTag("battlefield")
        val pause = compose.onNodeWithContentDescription("Pause & Settings")
        val before = battlefield.fetchSemanticsNode().boundsInRoot
        val pauseBefore = pause.fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("ASTRA SIMULATION DECK").assertIsDisplayed()
        compose.onNodeWithText("Hostile Contact").assertDoesNotExist()
        compose.runOnIdle { targeting.value = true }
        compose.onNodeWithText("A VERY LONG NAME FOR A SKILL · Choose an enemy").assertIsDisplayed()
        assertEquals(before, battlefield.fetchSemanticsNode().boundsInRoot)
        assertEquals(pauseBefore, pause.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithContentDescription("Cancel targeting").assertIsDisplayed().performClick()
        compose.onNodeWithText("ASTRA SIMULATION DECK").assertIsDisplayed()
    }
}
