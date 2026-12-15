package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.AttackLungeStyle
import com.example.starborn.feature.combat.viewmodel.CombatController
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.feature.mainmenu.BurgQuestDemo
import com.example.starborn.ui.theme.StarbornTheme
import java.io.File
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CombatPortraitMotionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun meleeMovesThePortraitWithTheHudAnchored() {
        verifyMotion("zeke", "zeke_shatter_blow", AttackLungeStyle.MELEE)
    }

    @Test fun castMovesThePortraitWithTheHudAnchored() {
        verifyMotion("nova", "nova_arc_tether", AttackLungeStyle.CAST)
    }

    private fun verifyMotion(actorId: String, skillId: String, style: AttackLungeStyle) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val capture = InstrumentationRegistry.getArguments().getString("capturePortraitMotion") == "true"
        val output = if (capture) File(context.getExternalFilesDir(null), "portrait-motion-cast-hold/${style.name.lowercase()}")
            .apply { mkdirs() } else null
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        instrumentation.runOnMainSync {
            services = AppServices(IsolatedProgressionContext(context), true)
            assertTrue(services.startDebugScenario("boss_titan_walker"))
            services.sessionStore.setPartyMembers(BurgQuestDemo.party)
            vm = CombatViewModelFactory(services, listOf("siren_skimmer", "spore_spitter"), tutorialsEnabled = false)
                .create(CombatViewModel::class.java)
        }
        try {
            compose.waitUntil(15_000) { vm.combatState != null }
            instrumentation.runOnMainSync {
                vm.setBackgroundPaused(true)
                val queue = CombatController::class.java.getDeclaredField("readyQueue").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val ready = queue.get(vm.runtime) as MutableList<String>
                if (actorId !in ready) ready.add(actorId)
                val metersField = CombatController::class.java.getDeclaredField("_atbMeters").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val meters = metersField.get(vm.runtime) as MutableStateFlow<Map<String, Float>>
                meters.value = mapOf(
                    "nova" to 0.52f, "zeke" to 0.77f, "orion" to 0.63f, "gh0st" to 0.83f,
                    "siren_skimmer" to 0.63f, "spore_spitter" to 0.84f, actorId to 1f
                )
                vm.selectReadyPlayer(actorId)
            }
            compose.setContent {
                key(vm) {
                    StarbornTheme {
                        CombatScreen(
                            rememberNavController(), vm, services.audioCuePlayer,
                            suppressFlashes = true, suppressScreenshake = true,
                            highContrastMode = false, largeTouchTargets = false,
                            showCombatActionText = true, overlayPaused = true
                        )
                    }
                }
            }

            val actor = vm.playerParty.single { it.id == actorId }
            val portrait = compose.onNodeWithContentDescription(actor.name, useUnmergedTree = true)
            val hp = compose.onNodeWithTag("combat-hp-$actorId", useUnmergedTree = true)
            val crew = compose.onNodeWithTag("combat-party")
            val readyPortrait = portrait.fetchSemanticsNode().boundsInRoot
            val readyHp = hp.fetchSemanticsNode().boundsInRoot
            val readyCrew = crew.fetchSemanticsNode().boundsInRoot
            saveFrame(output, "00-ready")
            compose.mainClock.autoAdvance = false
            instrumentation.runOnMainSync {
                val skill = vm.skillsForPlayer(actorId).single { it.id == skillId }
                assertTrue(vm.canUseSkill(actorId, skill))
                vm.useSkill(skill, listOf("spore_spitter"))
            }
            compose.waitUntil(4_000) { vm.lungeActorId.value == actorId }
            assertEquals(style, vm.lungeStyle.value)
            compose.mainClock.advanceTimeByFrame()
            compose.mainClock.advanceTimeByFrame()
            // Sample both moves on the same 16 ms frame grid.
            val positions = (0..18).map { frame ->
                if (frame > 0) compose.mainClock.advanceTimeByFrame()
                val bounds = portrait.fetchSemanticsNode().boundsInRoot
                if (frame in 6..14) {
                    assertEquals("HP stays in place during the lunge", readyHp, hp.fetchSemanticsNode().boundsInRoot)
                    assertEquals("The roster stays in place during the lunge", readyCrew, crew.fetchSemanticsNode().boundsInRoot)
                }
                if (frame == 15) assertEquals(actorId, vm.lungeActorInProgress.value)
                saveFrame(output, "step-${frame.toString().padStart(2, '0')}")
                bounds
            }
            assertTrue("The portrait advances upward", positions[7].center.y < positions.first().center.y)
            assertTrue("The portrait returns toward its original slot", positions[12].center.y > positions[7].center.y)
            if (style == AttackLungeStyle.CAST) {
                assertEquals("Cast holds at its peak", positions[7].center.y, positions[9].center.y, 1f)
            } else {
                assertTrue("Melee returns straight away", positions[9].center.y > positions[7].center.y + 2f)
            }
            assertTrue("Portrait remains visible", readyPortrait.width > 0 && positions[12].width > 0)
            assertEquals("The attack completes within the same frame window", null, vm.lungeActorInProgress.value)
        } finally {
            compose.mainClock.autoAdvance = true
            instrumentation.runOnMainSync {
                vm.viewModelScope.cancel()
                services.release()
            }
        }
    }

    private fun saveFrame(output: File?, name: String) {
        if (output == null) return
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(output, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
