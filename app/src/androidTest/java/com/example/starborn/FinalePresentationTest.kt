package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.*
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatController
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Isolated presentation fixture, not a campaign-earned balance result. */
class FinalePresentationTest {
    @get:Rule val compose = createComposeRule()

    // The authored boss cycles no longer queue these legacy recovery actions.
    // Exercise the real banner reducer deterministically, without racing live ATB.
    private fun queueRecovery(vm: CombatViewModel, actor: String, skill: String) {
        // A banner queued before composition can fade out behind the entry
        // transition. Let the transition and 3.2s phase cue finish first.
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(3_500)
        compose.waitUntil(8_000) {
            compose.mainClock.advanceTimeBy(100)
            compose.onAllNodesWithTag("combat-entry-transition").fetchSemanticsNodes().isEmpty()
        }
        compose.runOnUiThread {
            val state = requireNotNull(vm.combatState)
            val action = CombatAction.SkillUse(actor, skill, listOf(actor))
            val queued = CombatLogEntry.ActionQueued(state.round, actor, action)
            CombatController::class.java.getDeclaredMethod(
                "setCombatBanner", CombatLogEntry::class.java, CombatState::class.java,
                CombatAction::class.java, CombatState::class.java
            ).apply { isAccessible = true }.invoke(vm.runtime, queued, state, null, state)
        }
    }

    private fun awaitRecoveryFrame(label: String) {
        compose.mainClock.advanceTimeBy(360)
        compose.onNodeWithText(label, substring = true, ignoreCase = true).assertIsDisplayed()
        compose.onNodeWithText("Recovery window — attack or heal").assertIsDisplayed()
        compose.onNodeWithTag("combat-party").assertIsDisplayed()
        compose.waitForIdle()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    }

    @Test fun avatarRecoveryCue() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        var created = false
        instrumentation.runOnMainSync { services = AppServices(IsolatedProgressionContext(base), true) }
        try {
            SystemClock.sleep(1000)
            instrumentation.runOnMainSync {
                assertTrue(services.startDebugScenario("campaign_w5_mq25"))
                vm = CombatViewModelFactory(services, listOf("compliance_avatar"), tutorialsEnabled = false)
                    .create(CombatViewModel::class.java)
                created = true
            }
            compose.mainClock.autoAdvance = false
            compose.runOnUiThread { vm.setBackgroundPaused(true) }
            compose.setContent {
                StarbornTheme {
                    CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                        suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                        largeTouchTargets = false, showCombatActionText = true, overlayPaused = true)
                }
            }
            queueRecovery(vm, "compliance_avatar", "avatar_recalibration")
            awaitRecoveryFrame("Recalibrating Weapons")
            val output = File(base.getExternalFilesDir(null), "avatar-presentation").apply { mkdirs() }
            val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
            File(output, "recalibrating.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        } finally {
            instrumentation.runOnMainSync {
                if (created) { vm.runtime.close(); vm.viewModelScope.cancel() }
                services.release()
            }
        }
    }

    @Test fun openingCueAndPassiveLink() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = ApplicationProvider.getApplicationContext<Context>()
        val isolated = IsolatedProgressionContext(base)
        val output = File(base.getExternalFilesDir(null), "finale-presentation/${System.currentTimeMillis()}").apply { mkdirs() }
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        var createdVm = false
        fun capture(name: String) {
            val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
            File(output, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        instrumentation.runOnMainSync { services = AppServices(isolated, true) }
        try {
            SystemClock.sleep(1000)
            instrumentation.runOnMainSync {
                assertTrue(services.debugScenarioError, services.startDebugScenario("campaign_w6_mq30"))
                services.sessionStore.unlockSkill("nova_link")
                vm = CombatViewModelFactory(services, listOf("ascended_god"), tutorialsEnabled = false)
                    .create(CombatViewModel::class.java)
                createdVm = true
                File(output, "fixture.txt").writeText("Isolated MQ30 presentation fixture; not balance-calibrated.\n${services.sessionStore.state.value}")
            }
            compose.mainClock.autoAdvance = false
            compose.runOnUiThread { vm.setBackgroundPaused(true) }
            val holdRecovery = mutableStateOf(true)
            compose.setContent {
                StarbornTheme {
                    CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                        suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                        largeTouchTargets = false, showCombatActionText = true, overlayPaused = holdRecovery.value)
                }
            }
            queueRecovery(vm, "ascended_god", "gathering_silence")
            awaitRecoveryFrame("Gathering Silence")
            capture("gathering-silence")
            compose.runOnUiThread { holdRecovery.value = false }
            compose.waitUntil(30_000) {
                compose.mainClock.advanceTimeBy(50)
                instrumentation.runOnMainSync { vm.selectReadyPlayer("nova") }
                vm.awaitingAction.value == "nova"
            }
            instrumentation.runOnMainSync {
                vm.setBackgroundPaused(true)
                val field = CombatController::class.java.getDeclaredField("_state").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val flow = field.get(vm.runtime) as MutableStateFlow<CombatState?>
                val initial = requireNotNull(flow.value)
                flow.value = initial.copy(combatants = initial.combatants.mapValues { (_, actor) ->
                    actor.copy(hp = actor.combatant.stats.maxHp / 3, statusEffects = emptyList(), activeCooldowns = emptyMap())
                })
            }
            compose.mainClock.advanceTimeBy(500)
            compose.waitUntil(10_000) { compose.onAllNodesWithText("Abilities").fetchSemanticsNodes().isNotEmpty() }
            compose.onAllNodesWithText("Abilities").onFirst().performClick()
            compose.mainClock.advanceTimeBy(500)
            compose.runOnUiThread {
                assertTrue("nova_link" in vm.combatState!!.combatants.getValue("nova").combatant.talents)
                assertTrue(vm.activePlayerSkills().none { it.id == "nova_link" })
            }
            compose.onNodeWithText("Link").assertDoesNotExist()
            capture("passive-link-menu")
            File(output, "semantics.txt").writeText(compose.onAllNodes(isRoot(), useUnmergedTree = true).printToString())
            android.util.Log.i("FinalePresentation", "Evidence: ${output.absolutePath}")
        } finally {
            instrumentation.runOnMainSync {
                if (createdVm) { vm.runtime.close(); vm.viewModelScope.cancel() }
                services.release()
            }
        }
    }
}
