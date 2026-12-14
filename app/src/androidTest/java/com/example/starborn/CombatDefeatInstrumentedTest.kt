package com.example.starborn

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.presentation.combatDefeatPresentation
import com.example.starborn.feature.combat.ui.components.CombatDefeatDialog
import com.example.starborn.ui.theme.StarbornTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CombatDefeatInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun defeatWaitsForAPlayerActionBeforeTheExitFade() {
        val checkpoint = GameSessionState(roomId = "source_center")
        val presentation = combatDefeatPresentation(checkpoint.copy(battleCheckpoint = checkpoint), listOf("ascended_god"), demoMode = false)
        var exits = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            StarbornTheme {
                CombatDefeatDialog(presentation, emptyList(), highContrastMode = false, reducedMotion = false) { exits++ }
            }
        }
        compose.mainClock.advanceTimeBy(5_000)
        compose.onNodeWithText("Defeated").assertIsDisplayed()
        compose.onNodeWithText("Return to checkpoint").assertIsDisplayed()
        val button = compose.onNodeWithTag("combat-defeat-continue").assertIsEnabled()
        compose.runOnIdle { assertEquals(0, exits) }

        button.performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.runOnIdle { assertEquals(0, exits) }
        compose.mainClock.advanceTimeBy(600)
        compose.runOnIdle { assertEquals(1, exits) }
    }
}
