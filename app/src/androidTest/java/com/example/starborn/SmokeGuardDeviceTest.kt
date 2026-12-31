package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.*
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.*
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import java.io.File

class SmokeGuardDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun beforeLevelFourGuardIsUnchanged() = checkGuard("before", owned = false)
    @Test fun levelFourGuardShowsSmokeOnOneTap() = checkGuard("earned", owned = true)
    @Test fun legacyOwnerKeepsSmokeThroughMigration() = checkGuard("legacy", owned = true, legacy = true, scale = 1.35f)

    private fun checkGuard(name: String, owned: Boolean, legacy: Boolean = false, scale: Float = 1f) {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val folder = File(base.getExternalFilesDir(null), "guard-4q").apply { mkdirs() }
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(base), true) }
        var battle: CombatViewModel? = null
        try {
            val id = NovaWeaponUpgrades.SMOKE
            val level = if (owned) 4 else 3
            compose.runOnUiThread {
                assertTrue(services.startDebugScenario("crew_build_early"))
                val save = services.sessionStore.state.value
                services.sessionStore.restore(save.copy(
                    playerLevel = level, partyMemberLevels = save.partyMemberLevels + ("nova" to level),
                    playerXp = services.levelingManager.levelBounds(level).first,
                    partyMemberXp = save.partyMemberXp + ("nova" to services.levelingManager.levelBounds(level).first),
                    progressionPrototypeVersion = if (legacy) 0 else 1, purchasedSkillNodes = emptyMap(),
                    unlockedSkills = if (owned) setOf(id) else emptySet()
                ))
            }
            runBlocking {
                assertTrue(services.quickSave())
                assertEquals(if (legacy) 0 else 1, services.quickSaveInfo()?.state?.progressionPrototypeVersion)
                assertTrue(services.loadQuickSave())
                val first = services.sessionStore.state.value
                assertTrue(services.quickSave())
                assertTrue(services.loadQuickSave())
                val second = services.sessionStore.state.value
                assertEquals(1, second.progressionPrototypeVersion)
                assertEquals(owned, id in second.unlockedSkills)
                assertEquals(first.unlockedSkills, second.unlockedSkills)
                assertEquals(first.purchasedSkillNodes, second.purchasedSkillNodes)
                assertEquals(first.playerAp, second.playerAp)
            }
            val vm = compose.runOnUiThread {
                CombatViewModelFactory(services, listOf("welder_bot"), false).create(CombatViewModel::class.java)
            }
            battle = vm
            compose.waitUntil(15000) { vm.combatState != null }
            compose.runOnUiThread { World2Frames.stage(vm.runtime, active = "nova") }
            compose.setContent {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                    StarbornTheme {
                        CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                            suppressFlashes = legacy, suppressScreenshake = true, highContrastMode = legacy,
                            largeTouchTargets = legacy, showCombatActionText = true, overlayPaused = true)
                    }
                }
            }
            compose.mainClock.advanceTimeBy(600)
            val before = requireNotNull(vm.combatState)
            assertTrue(vm.skillsForPlayer("nova").none { it.id == id })
            assertEquals(owned, NovaWeaponUpgrades.hasSmokeGuard(before.combatants["nova"]))
            val button = compose.onNodeWithTag("combat-command-guard").assertIsDisplayed().assertIsEnabled()
            compose.mainClock.autoAdvance = false
            button.performTouchInput { click() }
            compose.mainClock.advanceTimeBy(400)
            val after = requireNotNull(vm.combatState)
            val actions = after.log.drop(before.log.size).filterIsInstance<CombatLogEntry.ActionQueued>()
            assertEquals(CombatAction.Defend("nova"), actions.single().action)
            val nova = after.combatants.getValue("nova")
            assertEquals(before.combatants.getValue("nova").momentum, nova.momentum)
            assertTrue(nova.statusEffects.any { it.id == "guard" })
            assertFalse(nova.statusEffects.any { it.id == "shield" })
            assertEquals(owned, nova.buffs.any { it.effect.stat == "evasion" && it.effect.value == 15 && it.remainingTurns == 2 })
            File(folder, "$name.txt").writeText(compose.onRoot(useUnmergedTree = true).printToString())
            val picture = compose.onRoot().captureToImage().asAndroidBitmap()
            File(folder, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val slot = hasTestTag("combat-message-slot")
            val label = compose.onNode(hasText("Smoke Bomb") and hasAnyAncestor(slot), useUnmergedTree = true)
            val cloud = compose.onNodeWithTag("smoke-guard-cloud", useUnmergedTree = true)
            if (owned) {
                val bounds = compose.onNode(slot, useUnmergedTree = true).getUnclippedBoundsInRoot()
                val detail = compose.onNodeWithText("Guard · +15 Evasion · 2 turns", useUnmergedTree = true)
                for (node in listOf(label, detail)) {
                    val text = node.assertIsDisplayed().getUnclippedBoundsInRoot()
                    assertTrue("Clipped label $text in $bounds", text.top >= bounds.top && text.bottom <= bounds.bottom)
                }
                compose.onAllNodesWithText("Smoke Bomb", useUnmergedTree = true).assertCountEquals(1)
                if (legacy) cloud.assertDoesNotExist() else cloud.assertIsDisplayed()
            } else {
                label.assertDoesNotExist()
                cloud.assertDoesNotExist()
            }
        } finally {
            compose.mainClock.autoAdvance = true
            compose.runOnUiThread { battle?.viewModelScope?.cancel(); services.release() }
        }
    }
}
