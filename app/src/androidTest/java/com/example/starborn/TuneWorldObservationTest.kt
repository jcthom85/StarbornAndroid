package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.ui.components.MaxOverchargeCutInBanner
import com.example.starborn.feature.combat.ui.components.MaxOverchargeCutInUi
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import java.io.File

/** Opt-in copies exported by TUNE_WORLD_AUDIT, never an installed player's saves. */
class TuneWorldObservationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun narrowChoirAndOrdinaryMaxWithReducedMotion() {
        val cast = MaxOverchargeCutInUi(1L, "nova", "Nova", "source_art_tune_world",
            "Tune World", "Nova · Source + Stun", "images/characters/emotes/nova_angry.png")
        val current = androidx.compose.runtime.mutableStateOf(cast)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.35f)) {
                StarbornTheme {
                    MaxOverchargeCutInBanner(current.value, reducedMotion = true, suppressFlashes = true,
                        onFinished = {}, modifier = Modifier.width(320.dp))
                }
            }
        }
        compose.mainClock.advanceTimeBy(240)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val folder = File(context.getExternalFilesDir(null), "tune-observed").apply { mkdirs() }
        File(folder, "narrow.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        for (text in listOf("MAX", "TUNE WORLD", "FOUR VOICES")) {
            val result = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(text).assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(result) }
            val layout = result.single()
            // Orbitron can exceed its rounded pixel width by a fraction of a pixel.
            assertEquals(text, text.length, layout.getLineEnd(0, visibleEnd = true))
            assertFalse(text, layout.isLineEllipsized(0) || layout.didOverflowHeight)
            assertTrue("$text at ${layout.size}, right edge ${layout.getLineRight(0)}",
                layout.getLineRight(0) <= layout.size.width + 1f)
        }
        compose.runOnUiThread {
            current.value = cast.copy(id = 2L, skillId = "nova_blast_wave", skillName = "Blast Wave")
        }
        compose.mainClock.advanceTimeBy(240)
        compose.onNodeWithText("BLAST WAVE").assertIsDisplayed()
        compose.onNodeWithText("NOVA · SOURCE + STUN").assertIsDisplayed()
        compose.onNodeWithText("FOUR VOICES").assertDoesNotExist()
    }

    @Test fun inspectAtZero() = observe(false)
    @Test fun spendEarnedMomentum() = observe(true)

    @Test fun choirWithLargeType() = observe(true, large = true)

    private fun observe(cast: Boolean, large: Boolean = false) {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val input = File(base.filesDir, "tune-world-device")
        Assume.assumeTrue(File(input, "game_session_slot2.pb").exists())
        val slot = requireNotNull(runBlocking { GameSessionPersistence(input).readSlot(2) })
        assertEquals("source_memory_stair_node_scale_02", slot.roomId)
        assertTrue("ms_credits_seen" in slot.completedMilestones && "source_art_tune_world" in slot.unlockedSkills)
        val output = File(base.getExternalFilesDir(null), "tune-observed").apply { mkdirs() }
        val services = compose.runOnUiThread { AppServices(IsolatedProgressionContext(base), true) }
        val vm = compose.runOnUiThread {
            services.sessionStore.restore(slot)
            services.inventoryService.restore(slot.inventory)
            CombatViewModelFactory(services, listOf("distorted_sentinel"), false).create(CombatViewModel::class.java)
        }
        fun capture(name: String) {
            File(output, "$name.txt").writeText(compose.onRoot(useUnmergedTree = true).printToString())
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            File(output, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides if (large) Density(density.density, 1.35f) else density) {
                    StarbornTheme {
                        CombatScreen(rememberNavController(), vm, services.audioCuePlayer, suppressFlashes = true,
                            suppressScreenshake = true, highContrastMode = false, largeTouchTargets = false,
                            showCombatActionText = true)
                    }
                }
            }
            compose.waitUntil(60000) {
                compose.mainClock.advanceTimeBy(50)
                compose.runOnUiThread {
                    vm.selectReadyPlayer("nova")
                    val actor = vm.awaitingAction.value
                    when {
                        actor == null -> false
                        actor != "nova" -> { vm.guard(); false }
                        cast && vm.runtime.momentumFor("nova") < 3 -> { vm.playerAttack("distorted_sentinel"); false }
                        else -> true
                    }
                }
            }
            compose.runOnUiThread { vm.setBackgroundPaused(true) }
            compose.mainClock.advanceTimeBy(500)
            compose.onNodeWithTag("combat-command-abilities").performClick()
            compose.mainClock.advanceTimeBy(400)
            val row = hasTestTag("combat-ability-row-source_art_tune_world")
            compose.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(6)
            compose.mainClock.advanceTimeBy(300)
            compose.onNode(row).assertIsDisplayed()
            capture(if (cast) "ready" else "unavailable")
            if (!cast) {
                compose.onNodeWithContentDescription("Tune World unavailable", substring = true).performClick()
                compose.mainClock.advanceTimeBy(400)
                compose.onNodeWithText("four voices", substring = true).assertIsDisplayed()
                compose.onNodeWithText("six Echoes", substring = true).assertIsDisplayed()
                capture("details")
                assertEquals(0, vm.runtime.momentumFor("nova"))
            } else {
                compose.onNodeWithContentDescription("Use Tune World").performClick()
                compose.mainClock.advanceTimeBy(270)
                compose.onNodeWithContentDescription("Orion, Gh0st, Nova and Zeke in harmony").assertIsDisplayed()
                compose.onNodeWithText("FOUR VOICES").assertIsDisplayed()
                compose.onNodeWithText("TUNE WORLD").assertIsDisplayed()
                capture(if (large) "cast-large" else "cast")
                val log = requireNotNull(vm.combatState).log
                File(output, if (large) "actions-large.txt" else "actions.txt").writeText(log.joinToString("\n"))
                assertTrue(log.filterIsInstance<CombatLogEntry.ActionQueued>().any {
                    (it.action as? CombatAction.SkillUse)?.skillId == "source_art_tune_world"
                })
                assertEquals(0, vm.runtime.momentumFor("nova"))
                compose.mainClock.advanceTimeBy(400)
                compose.onNodeWithText("FOUR VOICES").assertDoesNotExist()
            }
        } finally {
            compose.runOnUiThread { vm.runtime.close(); vm.viewModelScope.cancel(); services.release() }
        }
    }
}
