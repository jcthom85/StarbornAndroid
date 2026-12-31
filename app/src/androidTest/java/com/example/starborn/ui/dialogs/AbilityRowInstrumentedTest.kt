package com.example.starborn.ui.dialogs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.AndroidAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.domain.combat.SkillEconomy
import com.example.starborn.domain.model.Skill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AbilityRowInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun statusBlockedRowAndRecovery() = verifyStatusRow(1f)
    @Test fun statusBlockedRowAndRecoveryAtDoubleTextSize() = verifyStatusRow(2f)

    private fun verifyStatusRow(fontScale: Float) {
        val blocked = mutableStateOf(true)
        var uses = 0
        var details = 0
        val skill = Skill("nova_arc_tether", "Arc Tether", "nova", "active",
            basePower = 80, cooldown = 2, description = "Shock ability", scaling = "agility")
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                MaterialTheme {
                    Box(Modifier.width(270.dp)) {
                        AbilityRow(skill = skill, cooldownRemaining = 0,
                            canUse = !blocked.value,
                            unavailableReason = if (blocked.value) "Abilities blocked by status" else null,
                            highlighted = false, accent = Color.Cyan, border = Color.Cyan,
                            highContrastMode = false,
                            onDetails = { details++ }, onUse = { uses++ })
                    }
                }
            }
        }
        compose.onNodeWithText("Abilities blocked by status").assertIsDisplayed()
        if (fontScale >= 1.5f) {
            val explanationBounds = compose.onNodeWithText("Abilities blocked by status")
                .fetchSemanticsNode().boundsInRoot
            val useBounds = compose.onNodeWithText("Use").fetchSemanticsNode().boundsInRoot
            assertTrue("Large-text controls must sit below the explanation", useBounds.top >= explanationBounds.bottom)
        }
        compose.onNodeWithText("Use").assertIsDisplayed().assertIsNotEnabled().performClick()
        compose.runOnIdle { assertEquals(0, uses) }
        compose.onNodeWithContentDescription("Details for Arc Tether")
            .assertIsDisplayed().assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals(1, details)
            blocked.value = false
        }
        compose.onNodeWithText("Abilities blocked by status").assertDoesNotExist()
        compose.onNodeWithText("Use").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, uses) }
    }

    @Test fun insufficientMomentumKeepsDetailsAvailable() {
        val blast = Skill("nova_blast_wave", "Blast Wave", "nova", "active",
            basePower = 120, cooldown = 3, description = "Area damage")
        val payment = com.example.starborn.domain.combat.SkillEconomy.resolve(blast, 1)
        var details = 0
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(320.dp)) {
                    AbilityRow(skill = blast, cooldownRemaining = 0, momentum = 1,
                        canUse = payment.unavailable == null, unavailableReason = payment.unavailable,
                        highlighted = false, accent = Color.Cyan, border = Color.Cyan,
                        highContrastMode = false, onDetails = { details++ }, onUse = { error("Locked") })
                }
            }
        }
        compose.onNodeWithText("Need 1 more Momentum").assertIsDisplayed()
        compose.onNodeWithText("Use").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Details for Blast Wave").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, details) }
    }

    @Test fun overchargedAndCooldownCardsShowTacticalChipsAndCountdown() {
        val arc = Skill(
            id = "nova_arc_tether",
            name = "Arc Tether",
            character = "nova",
            type = "active",
            basePower = 80,
            cooldown = 2,
            description = "Lashes one target with a high-voltage tether.",
            combatTags = listOf("shock"),
            scaling = "agility",
            statusApplications = listOf("shock")
        )
        val grenade = Skill(
            id = "nova_pulse_grenade",
            name = "Pulse Grenade",
            character = "nova",
            type = "active",
            basePower = 85,
            cooldown = 3,
            description = "Throws an excavation charge at all foes.",
            combatTags = listOf("physical", "aoe"),
            scaling = "agility"
        )
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(340.dp)) {
                    androidx.compose.foundation.layout.Column {
                        AbilityRow(
                            skill = arc,
                            cooldownRemaining = 0,
                            canUse = true,
                            unavailableReason = null,
                            highlighted = false,
                            momentum = 3,
                            accent = Color(0xFF7BE4FF),
                            border = Color(0xFF5CCBE8),
                            highContrastMode = false,
                            onDetails = {},
                            onUse = {},
                            targetScopeLabel = "One enemy"
                        )
                        AbilityRow(
                            skill = grenade,
                            cooldownRemaining = 2,
                            canUse = false,
                            unavailableReason = "On cooldown",
                            highlighted = false,
                            momentum = 0,
                            accent = Color(0xFF7BE4FF),
                            border = Color(0xFF5CCBE8),
                            highContrastMode = false,
                            onDetails = {},
                            onUse = {},
                            targetScopeLabel = "All enemies"
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("0 min · Spend 3", substring = true).assertIsDisplayed()
        compose.onNodeWithText("⚡ 144% · Crit").assertIsDisplayed()
        compose.onNodeWithText("One enemy").assertIsDisplayed()
        compose.onNodeWithText("Use").assertIsEnabled()
        compose.onNodeWithText("On cooldown").assertIsDisplayed()
        compose.onNodeWithText("2").assertIsDisplayed().assertIsNotEnabled()
        val arcTitleBounds = compose.onNodeWithText("Arc Tether").fetchSemanticsNode().boundsInRoot
        val useBounds = compose.onNodeWithText("Use").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Use button ($useBounds) must sit below the skill title ($arcTitleBounds) for Maestro selectors",
            useBounds.top >= arcTitleBounds.bottom - 2f
        )
    }

    @Test fun inheritedElementAndBrittlePayoffAreVisibleBeforeUse() {
        val weaponElement = mutableStateOf<String?>(null)
        val kick = Skill("nova_hydraulic_kick", "Hydraulic Kick", "nova", "active",
            basePower = 30, cooldown = 2, description = "A powered kick.", scaling = "agility")
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(310.dp)) {
                    AbilityRow(
                        skill = kick, cooldownRemaining = 0, canUse = true, unavailableReason = null,
                        highlighted = false, infusedElement = weaponElement.value, brittleEnemy = true,
                        accent = Color.Cyan, border = Color.Cyan, highContrastMode = false,
                        onDetails = {}, onUse = {}
                    )
                }
            }
        }
        compose.onNodeWithText("PHYSICAL").assertIsDisplayed()
        compose.onNodeWithText("+50% damage against Brittle targets").assertIsDisplayed()
        compose.runOnIdle { weaponElement.value = "shock" }
        compose.onNodeWithText("SHOCK").assertIsDisplayed()
        compose.onNodeWithText("Weapon element", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Brittle rewards Physical hits").assertIsDisplayed()
        compose.onNodeWithText("Use").assertIsEnabled()
    }

    @Test fun cryoBypassExplainsConditionalDamageOnAnElementalWeapon() {
        val kick = Skill("nova_hydraulic_kick", "Hydraulic Kick", "nova", "active",
            basePower = 30, cooldown = 2, description = "A powered kick.", scaling = "agility")
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(310.dp)) {
                    AbilityRow(
                        skill = kick, cooldownRemaining = 0, canUse = true, unavailableReason = null,
                        highlighted = false, infusedElement = "shock", brittleEnemy = true, cryoBypass = true,
                        accent = Color.Cyan, border = Color.Cyan, highContrastMode = false,
                        onDetails = {}, onUse = {}
                    )
                }
            }
        }
        compose.onNodeWithText("SHOCK").assertIsDisplayed()
        compose.onNodeWithText("Cryo Bypass · Physical vs. Brittle (+50% damage)").assertIsDisplayed()
        compose.onNodeWithText("Use").assertIsEnabled()
    }

    @Test fun constructShowsFixedCostAndPartyScopeAtFullMomentum() {
        val assets = WorldAssetDataSource(AssetJsonReader(AndroidAssetProvider(
            InstrumentationRegistry.getInstrumentation().targetContext), MoshiProvider.instance))
        val skill = assets.loadSkills(1).single { it.id == SkillEconomy.CONSTRUCT }
        var uses = 0
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(340.dp)) {
                    AbilityRow(
                        skill = skill, cooldownRemaining = 0, canUse = true, unavailableReason = null,
                        highlighted = false, momentum = 3, accent = Color.Cyan, border = Color.Cyan,
                        highContrastMode = false, onDetails = {}, onUse = { uses++ },
                        targetScopeLabel = "All allies"
                    )
                }
            }
        }
        compose.onNodeWithText("All allies").assertIsDisplayed()
        compose.onNodeWithText("Spend 1 · Keep 2", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Restore 15 Stability", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Use").assertIsEnabled().performClick()
        assertEquals(1, uses)
    }

    @Test fun nanoRepairCardShowsPartyScope() {
        val repair = Skill(
            id = "orion_nano_repair",
            name = "Nano Repair",
            character = "orion",
            type = "active",
            basePower = 0,
            cooldown = 3,
            description = "Deploys medical nanites that grant Regen to all living allies.",
            combatTags = listOf("support"),
            scaling = "focus",
            statusApplications = listOf("regen"),
            targeting = "all_allies"
        )
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(340.dp)) {
                    AbilityRow(
                        skill = repair,
                        cooldownRemaining = 0,
                        canUse = true,
                        unavailableReason = null,
                        highlighted = false,
                        momentum = 0,
                        accent = Color(0xFF7BE4FF),
                        border = Color(0xFF5CCBE8),
                        highContrastMode = false,
                        onDetails = {},
                        onUse = {},
                        targetScopeLabel = "All allies"
                    )
                }
            }
        }
        compose.onNodeWithText("Nano Repair", ignoreCase = true).assertIsDisplayed()
        compose.onNodeWithText("All allies").assertIsDisplayed()
    }
}
