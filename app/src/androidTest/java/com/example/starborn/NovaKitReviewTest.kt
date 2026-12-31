package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.NovaWeaponUpgrades
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.feature.exploration.ui.components.PartyMemberDetailsDialog
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import java.io.File

/** Opt in with isolated copies exported by NovaKitDesktopTest. No player slots are read. */
class NovaKitReviewTest {
    @get:Rule val compose = createComposeRule()

    @Test fun campaign() = review(1)
    @Test fun postgameLarge() = review(2)

    @Test fun restoredSheetIncludesPurchasedMovesAndPrices() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val folder = File(context.filesDir, "nova-kit")
        Assume.assumeTrue(File(folder, "game_session_slot2.pb").exists())
        val saved = requireNotNull(runBlocking { GameSessionPersistence(folder).readSlot(2) })
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), true) }
        val vm = compose.runOnUiThread {
            services.sessionStore.restore(saved)
            services.inventoryService.restore(saved.inventory)
            ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
        }
        try {
            compose.waitUntil(15_000) { !vm.uiState.value.isLoading && vm.uiState.value.currentRoom != null }
            compose.runOnUiThread { vm.openPartyMemberDetails("nova") }
            compose.waitUntil(8_000) { vm.uiState.value.partyMemberDetails?.id == "nova" }
            val details = requireNotNull(vm.uiState.value.partyMemberDetails)
            compose.setContent {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.35f)) {
                    StarbornTheme { PartyMemberDetailsDialog(details) {} }
                }
            }
            for (move in listOf("Arc Tether", "Hydraulic Kick", "Breaker Bolt", "Scatter Charge")) {
                val label = compose.onNodeWithText("$move · 1 Momentum min", useUnmergedTree = true)
                label.performScrollTo().assertIsDisplayed()
                val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                label.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(layouts) }
                val layout = layouts.single()
                // Wrap-content chips can round a fractional glyph advance to an integer pixel.
                // Check every rendered line and the end of the price, including wrapped text.
                assertFalse("$move clipped vertically", layout.didOverflowHeight)
                assertEquals(layout.layoutInput.text.length, layout.getLineEnd(layout.lineCount - 1))
                for (line in 0 until layout.lineCount) {
                    assertFalse("$move shortened", layout.isLineEllipsized(line))
                    assertTrue("$move outside chip: ${layout.getLineRight(line)} of ${layout.size.width}",
                        layout.getLineRight(line) <= layout.size.width + 1f)
                }
            }
            val bitmap = compose.onNode(isDialog()).captureToImage().asAndroidBitmap()
            File(context.getExternalFilesDir(null), "sheet.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally {
            compose.runOnUiThread { vm.viewModelScope.cancel(); services.release() }
        }
    }

    private fun review(slot: Int) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val folder = File(context.filesDir, "nova-kit")
        Assume.assumeTrue(File(folder, "game_session_slot$slot.pb").exists())
        val saved = requireNotNull(runBlocking { GameSessionPersistence(folder).readSlot(slot) })
        val output = File(context.getExternalFilesDir(null), "nova-kit").apply { mkdirs() }
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(context), true) }
        var battle: CombatViewModel? = null
        try {
            compose.runOnUiThread {
                services.sessionStore.restore(saved)
                services.inventoryService.restore(saved.inventory)
            }
            runBlocking {
                repeat(2) {
                    assertTrue(services.quickSave())
                    assertTrue(services.loadQuickSave())
                    val restored = services.sessionStore.state.value
                    assertEquals(saved.playerAp, restored.playerAp)
                    assertEquals(saved.purchasedSkillNodes, restored.purchasedSkillNodes)
                    assertEquals(saved.unlockedSkills, restored.unlockedSkills)
                    assertEquals(saved.equippedWeapons, restored.equippedWeapons)
                    assertEquals(saved.partyMemberHp, restored.partyMemberHp)
                }
            }
            val vm = compose.runOnUiThread {
                CombatViewModelFactory(services, listOf("distorted_sentinel"), false).create(CombatViewModel::class.java)
            }
            battle = vm
            compose.waitUntil(15000) { vm.combatState != null }
            compose.runOnUiThread { World2Frames.stage(vm.runtime, active = "nova") }
            val list = vm.skillsForPlayer("nova")
            assertEquals(7 + slot, list.size)
            assertEquals(slot == 2, list.any { it.id == "source_art_tune_world" })
            assertTrue(list.none { it.id in NovaWeaponUpgrades.combatPassives })
            val large = slot == 2
            compose.mainClock.autoAdvance = false
            compose.setContent {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, if (large) 1.35f else 1f)) {
                    StarbornTheme {
                        CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                            suppressFlashes = true, suppressScreenshake = true, highContrastMode = large,
                            largeTouchTargets = large, showCombatActionText = true, overlayPaused = true)
                    }
                }
            }
            compose.mainClock.advanceTimeBy(600)
            compose.onNodeWithTag("combat-command-abilities").performClick()
            compose.mainClock.advanceTimeBy(400)
            File(output, "rows-$slot.txt").printWriter().use { log ->
                for ((index, skill) in list.withIndex()) {
                    compose.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(index)
                    compose.mainClock.advanceTimeBy(300)
                    val row = compose.onNodeWithTag("combat-ability-row-${skill.id}", useUnmergedTree = true)
                    row.assertIsDisplayed()
                    log.println(row.printToString())
                    if (index == 0 || index == list.lastIndex || index == 4) {
                        val frame = compose.onRoot().captureToImage().asAndroidBitmap()
                        File(output, "drawer-$slot-$index.png").outputStream().use {
                            frame.compress(Bitmap.CompressFormat.PNG, 100, it)
                        }
                    }
                }
            }
        } finally {
            compose.runOnUiThread { battle?.runtime?.close(); battle?.viewModelScope?.cancel(); services.release() }
        }
    }
}
