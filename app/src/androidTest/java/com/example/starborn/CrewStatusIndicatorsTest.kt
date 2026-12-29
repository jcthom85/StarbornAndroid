package com.example.starborn

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.feature.combat.ui.components.CrewStatusIndicators
import com.example.starborn.feature.combat.ui.components.StatusDetailsDialog
import com.example.starborn.feature.combat.ui.components.statusChipsFor
import com.example.starborn.ui.theme.StarbornTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CrewStatusIndicatorsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun coveredEffectKeepsDetailsAndReturnsWhenItsArtworkIsHidden() {
        val effects = listOf(StatusEffect("regen", 2))
        val covered = mutableStateOf(setOf("regen"))
        val inspecting = mutableStateOf(false)
        compose.setContent {
            StarbornTheme {
                CrewStatusIndicators(
                    effects, emptyList(), onInspect = { inspecting.value = true },
                    modifier = Modifier.width(70.dp).testTag("crew-effects"),
                    coveredStatusIds = covered.value
                )
                if (inspecting.value) {
                    StatusDetailsDialog("Nova", statusChipsFor(effects, emptyList())) { inspecting.value = false }
                }
            }
        }
        compose.onNodeWithTag("crew-status-icon", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("crew-status-details", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("2t").assertDoesNotExist()
        compose.onNodeWithTag("crew-effects").performClick()
        val effect = statusChipsFor(effects, emptyList()).single()
        compose.onNodeWithText(effect.title).assertIsDisplayed()
        compose.onNodeWithText("2 turns").assertIsDisplayed()
        effect.detail?.let { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onNodeWithTag("combat-status-close").performClick()
        compose.onNodeWithTag("combat-status-details").assertDoesNotExist()
        compose.runOnIdle {
            covered.value = emptySet()
        }
        compose.onNodeWithTag("crew-status-icon", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("crew-status-details", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun narrowRosterKeepsWholeIconsAndListsEveryEffectOnTap() {
        val effects = listOf(StatusEffect("stun", 2), StatusEffect("burn", 3), StatusEffect("wet", 4))
        val activeCount = mutableStateOf(2)
        compose.setContent {
            StarbornTheme {
                val visibleEffects = effects.take(activeCount.value)
                var inspecting by remember { mutableStateOf(false) }
                CrewStatusIndicators(
                    visibleEffects, emptyList(), onInspect = { inspecting = true },
                    modifier = Modifier.width(57.dp).testTag("crew-effects")
                )
                if (inspecting) {
                    StatusDetailsDialog("Nova", statusChipsFor(visibleEffects, emptyList())) { inspecting = false }
                }
            }
        }
        val row = compose.onNodeWithTag("crew-effects")
        fun assertFits(iconCount: Int) {
            val icons = compose.onAllNodesWithTag("crew-status-icon", useUnmergedTree = true)
            icons.assertCountEquals(iconCount)
            val slot = row.fetchSemanticsNode().boundsInRoot
            icons.fetchSemanticsNodes().forEach { icon ->
                assertTrue(icon.boundsInRoot.right <= slot.right)
            }
        }
        assertFits(2)
        compose.runOnIdle { activeCount.value = 3 }
        assertFits(1)
        compose.onNodeWithText("+2").assertIsDisplayed()
        row.performClick()
        compose.onNodeWithText("Active effects").assertIsDisplayed()
        compose.onNodeWithText("Nova").assertIsDisplayed()
        for (effect in statusChipsFor(effects, emptyList())) {
            compose.onNodeWithText(effect.title).assertIsDisplayed()
        }
    }
}
