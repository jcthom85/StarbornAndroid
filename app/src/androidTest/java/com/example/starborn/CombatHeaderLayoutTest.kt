package com.example.starborn

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.starborn.feature.combat.ui.components.CombatEncounterHeader
import com.example.starborn.feature.combat.ui.components.CombatPauseButton
import com.example.starborn.ui.theme.StarbornTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CombatHeaderLayoutTest {
    @get:Rule val compose = createComposeRule()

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
                            theme = null,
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
        compose.runOnIdle { targeting.value = true }
        compose.onNodeWithText("Choose an enemy").assertExists()
        compose.onNodeWithText("A very long name for a skill").assertExists()
        assertEquals(before, battlefield.fetchSemanticsNode().boundsInRoot)
        assertEquals(pauseBefore, pause.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithContentDescription("Cancel targeting").assertExists()
    }
}
